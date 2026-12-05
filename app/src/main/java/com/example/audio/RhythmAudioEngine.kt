package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import com.example.model.BarPattern
import com.example.model.BarSubdivision
import com.example.model.DrumVoice
import com.example.model.PlaybackPosition
import com.example.model.RhythmSequence
import com.example.model.TimeSignature
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Sample-accurate PCM audio mixer and step sequencer powered by AudioTrack (MODE_STREAM).
 * Uses a drift-free floating-point beat grid, strict session isolation to prevent overlapping
 * audio threads, native output sample rate, and multi-layer acoustic drum synthesis.
 */
class RhythmAudioEngine(
  private val onPositionChanged: (PlaybackPosition) -> Unit,
  private val onCycleCompleted: (completedSequenceId: Long) -> Unit,
) {
  private val sampleRate: Int = resolveNativeSampleRate()
  private val chunkFrames = 512

  // Round-robin acoustic drum variations pre-synthesized at initialization (zero GC in audio loop)
  private val kickVariants = Array(3) { idx -> synthesizeKickVariant(idx) }
  private val snareMainVariants = Array(3) { idx -> synthesizeSnareVariant(idx, isGhost = false) }
  private val snareGhostVariants = Array(2) { idx -> synthesizeSnareVariant(idx + 10, isGhost = true) }
  private val hatClosedVariants = Array(3) { idx -> synthesizeHiHatVariant(idx, isOpen = false) }
  private val hatOpenVariants = Array(2) { idx -> synthesizeHiHatVariant(idx + 10, isOpen = true) }
  private val clickDownbeatSamples = synthesizeClick(freqHz = 1320f, gain = 0.24f)
  private val clickBeatSamples = synthesizeClick(freqHz = 880f, gain = 0.16f)

  private val humanizeRng = Random(2026)
  private var kickRrIndex = 0
  private var snareRrIndex = 0
  private var hatRrIndex = 0

  private val lifecycleLock = Any()
  private val sessionCounter = AtomicLong(0L)
  @Volatile private var activeSessionId: Long = 0L
  @Volatile private var activeTrack: AudioTrack? = null

  @Volatile private var currentSequence: RhythmSequence? = null
  @Volatile private var queuedSequence: RhythmSequence? = null
  @Volatile private var bpm: Int = 105
  @Volatile private var swingAmount: Float = 0f
  @Volatile private var clickEnabled: Boolean = true
  @Volatile private var continuousMode: Boolean = true
  @Volatile private var loopedBarIndex: Int? = null
  @Volatile private var mutedVoices: Set<DrumVoice> = emptySet()

  private var audioThread: Thread? = null

  private class ActiveVoice(
    val buffer: FloatArray,
    var cursor: Int = 0,
    val gain: Float = 1f,
    var delaySamples: Int = 0,
    val sendToRoom: Float = 0.12f,
  )

  private fun resolveNativeSampleRate(): Int {
    val native =
      runCatching { AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC) }
        .getOrDefault(44100)
    return if (native in 22050..96000) native else 44100
  }

  fun updateSequence(sequence: RhythmSequence) {
    currentSequence = sequence
  }

  fun setNextSequence(sequence: RhythmSequence?) {
    queuedSequence = sequence
  }

  fun updateTempo(newBpm: Int) {
    bpm = newBpm.coerceIn(50, 220)
  }

  fun updateSwing(amount: Float) {
    swingAmount = amount.coerceIn(0f, 0.35f)
  }

  fun updateClickEnabled(enabled: Boolean) {
    clickEnabled = enabled
  }

  fun updateContinuousMode(enabled: Boolean) {
    continuousMode = enabled
  }

  fun updateLoopedBar(barIndex: Int?) {
    loopedBarIndex = barIndex?.coerceIn(0, BarPattern.MAX_BARS - 1)
  }

  fun updateMutedVoices(muted: Set<DrumVoice>) {
    mutedVoices = muted.toSet()
  }

  fun start(initialSequence: RhythmSequence) {
    synchronized(lifecycleLock) {
      if (activeSessionId != 0L && audioThread?.isAlive == true) return
      stopLocked()

      currentSequence = initialSequence
      val sessionId = sessionCounter.incrementAndGet()
      activeSessionId = sessionId

      val thread =
        Thread(
          {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            runAudioLoop(sessionId)
          },
          "PulseGridAudioThread-$sessionId",
        )
      audioThread = thread
      thread.start()
    }
  }

  fun stop() {
    synchronized(lifecycleLock) {
      stopLocked()
    }
  }

  private fun stopLocked() {
    activeSessionId = 0L
    val track = activeTrack
    if (track != null) {
      runCatching {
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
          track.pause()
        }
        track.flush()
      }
    }
    val thread = audioThread
    audioThread = null
    if (thread != null && thread != Thread.currentThread()) {
      try {
        thread.join(600)
      } catch (_: InterruptedException) {
        Thread.currentThread().interrupt()
      }
    }
  }

  fun release() {
    stop()
  }

  private fun runAudioLoop(sessionId: Long) {
    val minBufferBytes =
      AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
      ).coerceAtLeast(chunkFrames * 2)

    // Generous stream buffer (~120ms+) prevents underruns and sudden catch-up bursts
    val bufferSizeBytes = maxOf(minBufferBytes * 2, chunkFrames * 2 * 8)

    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(bufferSizeBytes)
        .build()

    activeTrack = track

    val mixBuffer = FloatArray(chunkFrames)
    val roomSendBuffer = FloatArray(chunkFrames)
    val pcmOut = ShortArray(chunkFrames)
    val activeVoices = ArrayList<ActiveVoice>(32)

    // Lightweight dual-tap damped room delay line (~45ms max) for natural acoustic space
    val roomDelaySize = 2048
    val roomDelayLine = FloatArray(roomDelaySize)
    val tap1Offset = (sampleRate * 0.0246f).toInt().coerceIn(1, roomDelaySize - 1)
    val tap2Offset = (sampleRate * 0.0405f).toInt().coerceIn(1, roomDelaySize - 1)
    var roomWriteIdx = 0
    var roomLowPass = 0f

    var totalSamplesWritten = 0L
    // Drift-free floating-point grid clock
    var gridStepSampleExact = 0.0
    var nextTriggerSample = 0L
    var barIndex = loopedBarIndex ?: 0
    var stepIndex = 0
    var cycleCount = 1

    try {
      // Prime one silent chunk so AudioTrack starts cleanly without initial underrun burst
      track.write(pcmOut, 0, chunkFrames, AudioTrack.WRITE_BLOCKING)
      track.play()

      while (activeSessionId == sessionId) {
        mixBuffer.fill(0f)
        roomSendBuffer.fill(0f)

        val chunkEndSample = totalSamplesWritten + chunkFrames
        while (nextTriggerSample < chunkEndSample && activeSessionId == sessionId) {
          val triggerAt = (nextTriggerSample - totalSamplesWritten).toInt().coerceIn(0, chunkFrames - 1)
          val seq = currentSequence
          val barCount = (seq?.bars?.size ?: BarPattern.MAX_BARS).coerceAtLeast(1)
          val lockedBar = loopedBarIndex?.coerceIn(0, barCount - 1)
          if (lockedBar != null && barIndex != lockedBar) {
            barIndex = lockedBar
            stepIndex = 0
          } else if (barIndex >= barCount) {
            barIndex = 0
            stepIndex = 0
          }

          val currentBar = seq?.bars?.getOrNull(barIndex)
          val stepsInBar = currentBar?.steps?.size ?: TimeSignature.FOUR_FOUR.totalSteps
          if (stepIndex >= stepsInBar) {
            stepIndex = 0
          }

          if (seq != null && currentBar != null) {
            triggerStepVoices(
              bar = currentBar,
              barIndex = barIndex,
              totalBars = barCount,
              stepIndex = stepIndex,
              startOffsetInChunk = triggerAt,
              activeVoices = activeVoices,
            )
            val beatIdx = stepIndex / currentBar.stepsPerBeat
            onPositionChanged(
              PlaybackPosition(
                barIndex = barIndex,
                stepIndex = stepIndex,
                beatIndex = beatIdx,
                cycleCount = cycleCount,
              )
            )
          }

          // Advance strictly on the exact Double-precision tempo grid for current bar subdivision
          val currentStepsPerQuarter =
            currentBar?.timeSignature?.stepsPerQuarterFor(currentBar.subdivision) ?: 4.0
          val currentBaseStepSamples = (sampleRate * 60.0) / (bpm * currentStepsPerQuarter)
          gridStepSampleExact += currentBaseStepSamples

          stepIndex++
          if (stepIndex >= stepsInBar) {
            stepIndex = 0
            if (lockedBar != null) {
              barIndex = lockedBar
              cycleCount++
            } else {
              barIndex++
              if (barIndex >= barCount) {
                barIndex = 0
                cycleCount++
                val finishedId = currentSequence?.id ?: 0L
                val nextSeq = queuedSequence
                if (continuousMode && nextSeq != null) {
                  currentSequence = nextSeq
                  queuedSequence = null
                }
                onCycleCompleted(finishedId)
              }
            }
          }

          val nextBar = currentSequence?.bars?.getOrNull(barIndex)
          val nextSpb = nextBar?.stepsPerBeat ?: 4
          val nextStepsPerQuarter =
            nextBar?.timeSignature?.stepsPerQuarterFor(nextBar.subdivision) ?: currentStepsPerQuarter
          val nextBaseStepSamples = (sampleRate * 60.0) / (bpm * nextStepsPerQuarter)
          // Apply binary swing only to straight even-subdivision bars
          val nextSwingDelay =
            if (nextBar?.subdivision == BarSubdivision.STRAIGHT &&
              nextSpb % 2 == 0 &&
              stepIndex % 2 == 1
            ) {
              nextBaseStepSamples * swingAmount
            } else {
              0.0
            }
          nextTriggerSample = (gridStepSampleExact + nextSwingDelay).toLong()
        }

        if (activeSessionId != sessionId) break

        var idx = activeVoices.size - 1
        while (idx >= 0) {
          val voice = activeVoices[idx]
          if (voice.delaySamples >= chunkFrames) {
            voice.delaySamples -= chunkFrames
            idx--
            continue
          }
          val chunkStart = voice.delaySamples.coerceIn(0, chunkFrames)
          val availableInChunk = chunkFrames - chunkStart
          val remaining = voice.buffer.size - voice.cursor
          val toCopy = min(remaining, availableInChunk)
          val sendAmt = voice.sendToRoom
          for (i in 0 until toCopy) {
            val sample = voice.buffer[voice.cursor + i] * voice.gain
            mixBuffer[chunkStart + i] += sample
            if (sendAmt > 0f) {
              roomSendBuffer[chunkStart + i] += sample * sendAmt
            }
          }
          voice.cursor += toCopy
          voice.delaySamples = 0
          if (voice.cursor >= voice.buffer.size) {
            activeVoices.removeAt(idx)
          }
          idx--
        }

        for (i in 0 until chunkFrames) {
          val tap1Idx = (roomWriteIdx - tap1Offset + roomDelaySize) % roomDelaySize
          val tap2Idx = (roomWriteIdx - tap2Offset + roomDelaySize) % roomDelaySize
          val earlyRef = (roomDelayLine[tap1Idx] * 0.58f + roomDelayLine[tap2Idx] * 0.42f)
          roomLowPass += 0.38f * (earlyRef - roomLowPass)
          roomDelayLine[roomWriteIdx] = roomSendBuffer[i] + roomLowPass * 0.28f
          roomWriteIdx = (roomWriteIdx + 1) % roomDelaySize

          val s = mixBuffer[i] + roomLowPass
          val driven = s * 1.08f
          val clipped =
            when {
              driven > 0.85f -> 0.85f + 0.15f * tanh((driven - 0.85f) * 2.2f)
              driven < -0.85f -> -0.85f + 0.15f * tanh((driven + 0.85f) * 2.2f)
              else -> driven
            }
          pcmOut[i] = (clipped.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }

        val written = track.write(pcmOut, 0, chunkFrames, AudioTrack.WRITE_BLOCKING)
        if (written <= 0) break
        totalSamplesWritten += written
      }
    } finally {
      if (activeTrack === track) {
        activeTrack = null
      }
      runCatching {
        track.pause()
        track.flush()
        track.stop()
      }
      runCatching { track.release() }
    }
  }

  private fun triggerStepVoices(
    bar: BarPattern,
    barIndex: Int,
    totalBars: Int,
    stepIndex: Int,
    startOffsetInChunk: Int,
    activeVoices: MutableList<ActiveVoice>,
  ) {
    val hits = bar.steps.getOrNull(stepIndex) ?: emptySet()
    val muted = mutedVoices
    val spb = bar.stepsPerBeat
    val isDownbeat = stepIndex == 0
    val isBeatStart = stepIndex % spb == 0
    val subInBeat = stepIndex % spb
    val isEighthLike =
      when (spb) {
        6 -> subInBeat == 0 || subInBeat == 3
        3 -> subInBeat == 0 || subInBeat == 2
        else -> stepIndex % 2 == 0
      }

    if (DrumVoice.KICK in hits && DrumVoice.KICK !in muted) {
      val variant = kickVariants[kickRrIndex % kickVariants.size]
      kickRrIndex++
      val velJitter = 0.94f + humanizeRng.nextFloat() * 0.10f
      val accent = if (isDownbeat) 1.0f else if (isBeatStart) 0.92f else 0.82f
      val microDelay = if (isDownbeat) 0 else humanizeRng.nextInt(0, 40)
      activeVoices +=
        ActiveVoice(
          buffer = variant,
          gain = accent * velJitter * 0.95f,
          delaySamples = startOffsetInChunk + microDelay,
          sendToRoom = 0.08f,
        )
    }

    if (DrumVoice.SNARE in hits && DrumVoice.SNARE !in muted) {
      val isBackbeat = isStrongSnareBeat(bar, stepIndex)
      val isFillHit = barIndex == totalBars - 1 && stepIndex >= (bar.steps.size * 5) / 8
      val useGhost = !isBackbeat && !isFillHit && !isBeatStart
      val buffer =
        if (useGhost) {
          snareGhostVariants[snareRrIndex % snareGhostVariants.size]
        } else {
          snareMainVariants[snareRrIndex % snareMainVariants.size]
        }
      snareRrIndex++
      val velJitter = 0.92f + humanizeRng.nextFloat() * 0.14f
      val dynamicGain =
        when {
          isBackbeat -> 0.88f
          isFillHit -> 0.72f
          useGhost -> 0.44f
          else -> 0.66f
        }
      val microDelay = humanizeRng.nextInt(4, 72)
      activeVoices +=
        ActiveVoice(
          buffer = buffer,
          gain = dynamicGain * velJitter,
          delaySamples = startOffsetInChunk + microDelay,
          sendToRoom = if (useGhost) 0.12f else 0.22f,
        )
    }

    if (DrumVoice.HI_HAT in hits && DrumVoice.HI_HAT !in muted) {
      val isPhrasePickup = barIndex == totalBars - 1 && stepIndex == bar.steps.size - 2
      val isOffbeatAccent = isEighthLike && !isBeatStart && humanizeRng.nextFloat() < 0.30f
      val isOpen = isPhrasePickup || isOffbeatAccent
      val buffer =
        if (isOpen) {
          hatOpenVariants[hatRrIndex % hatOpenVariants.size]
        } else {
          hatClosedVariants[hatRrIndex % hatClosedVariants.size]
        }
      hatRrIndex++
      val velJitter = 0.90f + humanizeRng.nextFloat() * 0.16f
      val dynamicGain =
        when {
          isOpen -> 0.78f
          isBeatStart -> 0.84f
          isEighthLike -> 0.62f
          else -> 0.42f
        }
      val microDelay = humanizeRng.nextInt(0, 60)
      activeVoices +=
        ActiveVoice(
          buffer = buffer,
          gain = dynamicGain * velJitter,
          delaySamples = startOffsetInChunk + microDelay,
          sendToRoom = if (isOpen) 0.18f else 0.10f,
        )
    }

    val clickInterval = bar.timeSignature.clickStepIntervalFor(bar.subdivision)
    if (clickEnabled && stepIndex % clickInterval == 0) {
      val isBarDownbeat = stepIndex == 0 && (barIndex == 0 || loopedBarIndex == barIndex)
      activeVoices +=
        ActiveVoice(
          buffer = if (isBarDownbeat) clickDownbeatSamples else clickBeatSamples,
          gain = 0.80f,
          delaySamples = startOffsetInChunk,
          sendToRoom = 0f,
        )
    }
  }

  private fun isStrongSnareBeat(bar: BarPattern, step: Int): Boolean {
    val spb = bar.stepsPerBeat
    val beat = step / spb
    val sub = step % spb
    if (sub != 0) return false
    return when (bar.timeSignature) {
      TimeSignature.TWO_FOUR -> beat == 1
      TimeSignature.THREE_FOUR -> beat == 1 || beat == 2
      TimeSignature.FOUR_FOUR -> beat == 1 || beat == 3
      TimeSignature.FIVE_FOUR -> beat == 1 || beat == 3 || beat == 4
      TimeSignature.FIVE_EIGHT -> beat == 2 || beat == 3
      TimeSignature.SIX_EIGHT -> beat == 3
      TimeSignature.SEVEN_EIGHT -> beat == 2 || beat == 5
      TimeSignature.NINE_EIGHT -> beat == 3 || beat == 6
    }
  }

  private fun synthesizeKickVariant(variantSeed: Int): FloatArray {
    val length = (sampleRate * 0.26f).toInt()
    val out = FloatArray(length)
    val rng = Random(100 + variantSeed * 17)
    val baseHz = 47.0 + variantSeed * 1.4
    val pitchDropHz = 105.0 + variantSeed * 6.0
    var phase = 0.0
    var harmonicPhase = 0.0
    var lpNoise = 0f

    for (i in 0 until length) {
      val t = i.toFloat() / sampleRate
      val freq = baseHz + pitchDropHz * exp(-t * 40.0)
      phase += 2.0 * PI * freq / sampleRate
      harmonicPhase += 2.0 * PI * (freq * 2.02) / sampleRate

      val ampEnv = exp(-t * 13.5).toFloat()
      val attackSmooth = (t / 0.002f).coerceIn(0f, 1f)
      val subBody = (sin(phase) * 0.88 + sin(harmonicPhase) * 0.16).toFloat() * ampEnv * attackSmooth

      val white = rng.nextFloat() * 2f - 1f
      lpNoise += 0.25f * (white - lpNoise)
      val beaterEnv = exp(-t * 210.0).toFloat()
      val beaterClick =
        (sin(2.0 * PI * (1550.0 + variantSeed * 90.0) * t).toFloat() * 0.22f + lpNoise * 0.30f) *
          beaterEnv

      val raw = subBody * 0.92f + beaterClick
      out[i] = tanh(raw * 1.35f) * 0.88f
    }
    return out
  }

  private fun synthesizeSnareVariant(variantSeed: Int, isGhost: Boolean): FloatArray {
    val durationSec = if (isGhost) 0.11f else 0.21f
    val length = (sampleRate * durationSec).toInt()
    val out = FloatArray(length)
    val rng = Random(420 + variantSeed * 31)

    val shellHz = 178.0 + (variantSeed % 3) * 4.5
    val overtoneHz = shellHz * 1.62
    var phase1 = 0.0
    var phase2 = 0.0
    var prevWhite = 0f
    var hp1 = 0f
    var bpState = 0f

    for (i in 0 until length) {
      val t = i.toFloat() / sampleRate
      val pitchDrop = 48.0 * exp(-t * 58.0)
      phase1 += 2.0 * PI * (shellHz + pitchDrop) / sampleRate
      phase2 += 2.0 * PI * (overtoneHz + pitchDrop * 1.2) / sampleRate

      val shellDecay = if (isGhost) 42.0f else 26.0f
      val body =
        (sin(phase1) * 0.72 + sin(phase2) * 0.28).toFloat() *
          exp(-t * shellDecay) *
          (if (isGhost) 0.30f else 0.44f)

      val white = rng.nextFloat() * 2f - 1f
      hp1 = 0.76f * (hp1 + white - prevWhite)
      prevWhite = white
      bpState += 0.28f * (hp1 - bpState)
      val wireTop = hp1 - bpState * 0.45f

      val wireSwell = (t / 0.0045f).coerceIn(0.25f, 1f)
      val wireDecay = if (isGhost) 34.0f else 18.5f
      val wires = (wireTop * 0.65f + bpState * 0.45f) * exp(-t * wireDecay) * wireSwell * (if (isGhost) 0.42f else 0.64f)

      val stick = if (!isGhost && t < 0.006f) (sin(2.0 * PI * 2400.0 * t).toFloat() * (1f - t / 0.006f) * 0.20f) else 0f

      out[i] = tanh((body + wires + stick) * 1.25f) * 0.86f
    }
    return out
  }

  private fun synthesizeHiHatVariant(variantSeed: Int, isOpen: Boolean): FloatArray {
    val durationSec = if (isOpen) 0.145f else 0.048f + (variantSeed % 3) * 0.006f
    val length = (sampleRate * durationSec).toInt()
    val out = FloatArray(length)
    val rng = Random(1337 + variantSeed * 53)

    val baseScale = 1.0 + (variantSeed % 3) * 0.018
    val freqs = doubleArrayOf(205.3, 304.1, 369.6, 522.7, 540.4, 801.0).map { it * baseScale }
    val phases = DoubleArray(freqs.size)

    var prev1 = 0f
    var prev2 = 0f
    var metalPrev = 0f

    for (i in 0 until length) {
      val t = i.toFloat() / sampleRate
      var metalSum = 0f
      for (p in freqs.indices) {
        phases[p] += 2.0 * PI * freqs[p] / sampleRate
        val s = sin(phases[p]).toFloat()
        metalSum += if (s >= 0f) 0.18f else -0.18f
      }
      val metalHp = metalSum - 0.82f * metalPrev
      metalPrev = metalSum

      val white = rng.nextFloat() * 2f - 1f
      val airHp = white - 1.18f * prev1 + 0.42f * prev2
      prev2 = prev1
      prev1 = white

      val decay = if (isOpen) 23f else 78f - (variantSeed % 3) * 6f
      val stickPing =
        if (t < 0.004f) sin(2.0 * PI * 4700.0 * t).toFloat() * (1f - t / 0.004f) * 0.22f
        else 0f

      val mixed = (airHp * 0.56f + metalHp * 0.44f) * exp(-t * decay) + stickPing
      out[i] = mixed * (if (isOpen) 0.46f else 0.40f)
    }
    return out
  }

  private fun synthesizeClick(freqHz: Float, gain: Float): FloatArray {
    val length = (sampleRate * 0.028f).toInt()
    val out = FloatArray(length)
    for (i in 0 until length) {
      val t = i.toFloat() / sampleRate
      out[i] = sin(2.0 * PI * freqHz * t).toFloat() * exp(-t * 105.0f) * gain
    }
    return out
  }
}
