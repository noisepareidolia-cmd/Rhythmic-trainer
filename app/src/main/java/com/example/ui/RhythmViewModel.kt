package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RhythmAudioEngine
import com.example.model.BarPattern
import com.example.model.BarSubdivision
import com.example.model.ComplexityLevel
import com.example.model.DrumVoice
import com.example.model.GrooveStyle
import com.example.model.PlaybackPosition
import com.example.model.RhythmSequence
import com.example.model.SubdivisionPreference
import com.example.model.TimeSignature
import com.example.rhythm.RhythmGenerator
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PulseGridUiState(
  val currentSequence: RhythmSequence,
  val nextSequence: RhythmSequence,
  val isPlaying: Boolean = false,
  val playbackPosition: PlaybackPosition = PlaybackPosition(),
  val bpm: Int = 105,
  val style: GrooveStyle = GrooveStyle.HIP_HOP,
  val complexity: ComplexityLevel = ComplexityLevel.RANDOM,
  val subdivisionPreference: SubdivisionPreference = SubdivisionPreference.MIXED,
  val continuousMode: Boolean = true,
  val mixedMetersEnabled: Boolean = false,
  val barTimeSignatures: List<TimeSignature> =
    List(BarPattern.MAX_BARS) { TimeSignature.FOUR_FOUR },
  val barSubdivisions: List<BarSubdivision> =
    List(BarPattern.MAX_BARS) { BarSubdivision.STRAIGHT },
  val loopedBarIndex: Int? = null,
  val mutedVoices: Set<DrumVoice> = emptySet(),
  val clickEnabled: Boolean = true,
  val swingEnabled: Boolean = false,
)

class RhythmViewModel : ViewModel() {

  private val generator = RhythmGenerator()
  private val sequenceIdCounter = AtomicLong(1L)
  private val tapTimestamps = ArrayDeque<Long>(4)

  private val initialCurrent =
    generator.generateFourBarSequence(
      style = GrooveStyle.HIP_HOP,
      complexity = ComplexityLevel.RANDOM,
      sequenceId = sequenceIdCounter.getAndIncrement(),
      subdivisionPreference = SubdivisionPreference.MIXED,
    )
  private val initialNext =
    generator.generateFourBarSequence(
      style = GrooveStyle.HIP_HOP,
      complexity = ComplexityLevel.RANDOM,
      sequenceId = sequenceIdCounter.getAndIncrement(),
      subdivisionPreference = SubdivisionPreference.MIXED,
    )

  private val _uiState =
    MutableStateFlow(
      PulseGridUiState(
        currentSequence = initialCurrent,
        nextSequence = initialNext,
        barSubdivisions = initialCurrent.bars.map { it.subdivision },
      )
    )
  val uiState: StateFlow<PulseGridUiState> = _uiState.asStateFlow()

  private val audioEngine =
    RhythmAudioEngine(
      onPositionChanged = { pos ->
        _uiState.update { it.copy(playbackPosition = pos) }
      },
      onCycleCompleted = { _ ->
        handleCycleCompleted()
      },
    )

  init {
    audioEngine.updateSequence(initialCurrent)
    audioEngine.setNextSequence(initialNext)
  }

  fun togglePlayPause() {
    val current = _uiState.value
    if (current.isPlaying) {
      audioEngine.stop()
      _uiState.update {
        val resetBar = it.loopedBarIndex ?: 0
        it.copy(
          isPlaying = false,
          playbackPosition =
            PlaybackPosition(
              barIndex = resetBar,
              stepIndex = 0,
              beatIndex = 0,
              cycleCount = it.playbackPosition.cycleCount,
            ),
        )
      }
    } else {
      audioEngine.updateTempo(current.bpm)
      audioEngine.updateSwing(if (current.swingEnabled) 0.22f else 0f)
      audioEngine.updateClickEnabled(current.clickEnabled)
      audioEngine.updateContinuousMode(current.continuousMode)
      audioEngine.updateLoopedBar(current.loopedBarIndex)
      audioEngine.updateMutedVoices(current.mutedVoices)
      audioEngine.setNextSequence(if (current.continuousMode) current.nextSequence else null)
      _uiState.update { it.copy(isPlaying = true) }
      audioEngine.start(current.currentSequence)
    }
  }

  fun regenerateNow() {
    val state = _uiState.value
    val freshCurrent =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    audioEngine.updateSequence(freshCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        currentSequence = freshCurrent,
        nextSequence = freshNext,
        barTimeSignatures = freshCurrent.bars.map { bar -> bar.timeSignature },
        barSubdivisions = freshCurrent.bars.map { bar -> bar.subdivision },
      )
    }
  }

  fun rerollUpcoming() {
    val state = _uiState.value
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update { it.copy(nextSequence = freshNext) }
  }

  fun removeBar(barIndex: Int) {
    val state = _uiState.value
    if (state.currentSequence.bars.size <= BarPattern.MIN_BARS) return
    if (barIndex !in state.currentSequence.bars.indices) return

    val updatedCurrent = state.currentSequence.removeBarAt(barIndex)
    val updatedMeters = updatedCurrent.bars.map { it.timeSignature }
    val updatedSubs = updatedCurrent.bars.map { it.subdivision }
    val updatedLoop =
      when (val currentLoop = state.loopedBarIndex) {
        null -> null
        barIndex -> null
        else -> if (currentLoop > barIndex) currentLoop - 1 else currentLoop
      }
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = updatedMeters,
        barSubdivisions = updatedSubs,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )

    audioEngine.updateLoopedBar(updatedLoop)
    audioEngine.updateSequence(updatedCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)

    _uiState.update {
      val safeBarIndex =
        it.playbackPosition.barIndex.coerceIn(0, updatedCurrent.bars.lastIndex)
      it.copy(
        currentSequence = updatedCurrent,
        nextSequence = freshNext,
        barTimeSignatures = updatedMeters,
        barSubdivisions = updatedSubs,
        loopedBarIndex = updatedLoop,
        playbackPosition = it.playbackPosition.copy(barIndex = safeBarIndex),
      )
    }
  }

  fun addBar() {
    val state = _uiState.value
    val currentSize = state.currentSequence.bars.size
    if (currentSize >= BarPattern.MAX_BARS) return

    val meterForNewBar =
      if (state.mixedMetersEnabled) TimeSignature.entries.random()
      else state.barTimeSignatures.lastOrNull() ?: TimeSignature.FOUR_FOUR
    val subForNewBar =
      when (state.subdivisionPreference) {
        SubdivisionPreference.STRAIGHT -> BarSubdivision.STRAIGHT
        SubdivisionPreference.TRIPLET -> BarSubdivision.TRIPLET
        SubdivisionPreference.SEXTUPLET -> BarSubdivision.SEXTUPLET
        SubdivisionPreference.MIXED -> BarSubdivision.entries.random()
      }

    val newBar =
      generator.generateBar(
        barIndex = currentSize,
        timeSignature = meterForNewBar,
        style = state.style,
        complexity = state.complexity,
        subdivision = subForNewBar,
        isFillBar = (currentSize == BarPattern.MAX_BARS - 1),
      )
    val updatedCurrent = state.currentSequence.addBar(newBar)
    val updatedMeters = updatedCurrent.bars.map { it.timeSignature }
    val updatedSubs = updatedCurrent.bars.map { it.subdivision }
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = updatedMeters,
        barSubdivisions = updatedSubs,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )

    audioEngine.updateSequence(updatedCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)

    _uiState.update {
      it.copy(
        currentSequence = updatedCurrent,
        nextSequence = freshNext,
        barTimeSignatures = updatedMeters,
        barSubdivisions = updatedSubs,
      )
    }
  }

  fun toggleMixedMeters() {
    val state = _uiState.value
    val nextMixed = !state.mixedMetersEnabled
    val barCount = state.currentSequence.bars.size
    val targetMeters = List(barCount) { TimeSignature.FOUR_FOUR }

    val freshCurrent =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = targetMeters,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = nextMixed,
      )
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = targetMeters,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = nextMixed,
      )
    audioEngine.updateSequence(freshCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        mixedMetersEnabled = nextMixed,
        barTimeSignatures = freshCurrent.bars.map { bar -> bar.timeSignature },
        barSubdivisions = freshCurrent.bars.map { bar -> bar.subdivision },
        currentSequence = freshCurrent,
        nextSequence = freshNext,
      )
    }
  }

  fun setBarTimeSignature(barIndex: Int, timeSignature: TimeSignature) {
    val state = _uiState.value
    if (barIndex !in state.currentSequence.bars.indices) return
    val updatedMeters = state.barTimeSignatures.toMutableList()
    updatedMeters[barIndex] = timeSignature
    val barSubdivision = state.currentSequence.bars[barIndex].subdivision

    val newBar =
      generator.generateBar(
        barIndex = barIndex,
        timeSignature = timeSignature,
        style = state.style,
        complexity = state.complexity,
        subdivision = barSubdivision,
        isFillBar = (barIndex == state.currentSequence.bars.lastIndex),
      )
    val updatedCurrent = state.currentSequence.replaceBar(barIndex, newBar)
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = updatedMeters,
        barSubdivisions = state.barSubdivisions,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )

    audioEngine.updateSequence(updatedCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        barTimeSignatures = updatedMeters,
        currentSequence = updatedCurrent,
        nextSequence = freshNext,
      )
    }
  }

  fun setBarSubdivision(barIndex: Int, subdivision: BarSubdivision) {
    val state = _uiState.value
    if (barIndex !in state.currentSequence.bars.indices) return
    val updatedSubs = state.barSubdivisions.toMutableList()
    updatedSubs[barIndex] = subdivision
    val barMeter = state.currentSequence.bars[barIndex].timeSignature

    val newBar =
      generator.generateBar(
        barIndex = barIndex,
        timeSignature = barMeter,
        style = state.style,
        complexity = state.complexity,
        subdivision = subdivision,
        isFillBar = (barIndex == state.currentSequence.bars.lastIndex),
      )
    val updatedCurrent = state.currentSequence.replaceBar(barIndex, newBar)
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        barSubdivisions = updatedSubs,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )

    audioEngine.updateSequence(updatedCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        barSubdivisions = updatedSubs,
        currentSequence = updatedCurrent,
        nextSequence = freshNext,
      )
    }
  }

  fun toggleBarLoop(barIndex: Int) {
    val maxIndex = _uiState.value.currentSequence.bars.lastIndex
    val validIndex = barIndex.coerceIn(0, maxIndex)
    val currentLoop = _uiState.value.loopedBarIndex
    val nextLoop = if (currentLoop == validIndex) null else validIndex
    audioEngine.updateLoopedBar(nextLoop)
    _uiState.update { state ->
      val updatedPos =
        if (!state.isPlaying) {
          state.playbackPosition.copy(
            barIndex = nextLoop ?: 0,
            stepIndex = 0,
            beatIndex = 0,
          )
        } else {
          state.playbackPosition
        }
      state.copy(loopedBarIndex = nextLoop, playbackPosition = updatedPos)
    }
  }

  fun clearBarLoop() {
    if (_uiState.value.loopedBarIndex == null) return
    audioEngine.updateLoopedBar(null)
    _uiState.update { state ->
      val updatedPos =
        if (!state.isPlaying) {
          state.playbackPosition.copy(barIndex = 0, stepIndex = 0, beatIndex = 0)
        } else {
          state.playbackPosition
        }
      state.copy(loopedBarIndex = null, playbackPosition = updatedPos)
    }
  }

  fun setBpm(newBpm: Int) {
    val clamped = newBpm.coerceIn(50, 220)
    audioEngine.updateTempo(clamped)
    _uiState.update { it.copy(bpm = clamped) }
  }

  fun adjustBpm(delta: Int) {
    setBpm(_uiState.value.bpm + delta)
  }

  fun tapTempo(nowMs: Long = System.currentTimeMillis()) {
    val last = tapTimestamps.lastOrNull()
    if (last != null && nowMs - last > 2000L) {
      tapTimestamps.clear()
    }
    if (tapTimestamps.size >= 4) {
      tapTimestamps.removeFirst()
    }
    tapTimestamps.addLast(nowMs)
    if (tapTimestamps.size >= 2) {
      val intervals =
        tapTimestamps.zipWithNext { a, b -> (b - a).coerceAtLeast(150L) }
      val avgMs = intervals.average()
      val computedBpm = (60000.0 / avgMs).toInt().coerceIn(50, 220)
      setBpm(computedBpm)
    }
  }

  fun selectStyle(style: GrooveStyle) {
    val state = _uiState.value
    if (state.style == style) return
    val freshCurrent =
      generator.generateFourBarSequence(
        style = style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    val freshNext =
      generator.generateFourBarSequence(
        style = style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    audioEngine.updateSequence(freshCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        style = style,
        currentSequence = freshCurrent,
        nextSequence = freshNext,
        barTimeSignatures = freshCurrent.bars.map { bar -> bar.timeSignature },
        barSubdivisions = freshCurrent.bars.map { bar -> bar.subdivision },
      )
    }
  }

  fun selectComplexity(complexity: ComplexityLevel) {
    val state = _uiState.value
    if (state.complexity == complexity) return
    val freshCurrent =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = state.subdivisionPreference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    audioEngine.updateSequence(freshCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        complexity = complexity,
        currentSequence = freshCurrent,
        nextSequence = freshNext,
        barTimeSignatures = freshCurrent.bars.map { bar -> bar.timeSignature },
        barSubdivisions = freshCurrent.bars.map { bar -> bar.subdivision },
      )
    }
  }

  fun selectSubdivisionPreference(preference: SubdivisionPreference) {
    val state = _uiState.value
    if (state.subdivisionPreference == preference) return
    val freshCurrent =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = preference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    val freshNext =
      generator.generateFourBarSequence(
        style = state.style,
        complexity = state.complexity,
        sequenceId = sequenceIdCounter.getAndIncrement(),
        barTimeSignatures = state.barTimeSignatures,
        subdivisionPreference = preference,
        randomizeMeters = state.mixedMetersEnabled,
      )
    audioEngine.updateSequence(freshCurrent)
    audioEngine.setNextSequence(if (state.continuousMode) freshNext else null)
    _uiState.update {
      it.copy(
        subdivisionPreference = preference,
        currentSequence = freshCurrent,
        nextSequence = freshNext,
        barTimeSignatures = freshCurrent.bars.map { bar -> bar.timeSignature },
        barSubdivisions = freshCurrent.bars.map { bar -> bar.subdivision },
      )
    }
  }

  fun toggleContinuousMode() {
    val nextEnabled = !_uiState.value.continuousMode
    audioEngine.updateContinuousMode(nextEnabled)
    audioEngine.setNextSequence(if (nextEnabled) _uiState.value.nextSequence else null)
    _uiState.update { it.copy(continuousMode = nextEnabled) }
  }

  fun toggleClick() {
    val nextEnabled = !_uiState.value.clickEnabled
    audioEngine.updateClickEnabled(nextEnabled)
    _uiState.update { it.copy(clickEnabled = nextEnabled) }
  }

  fun toggleSwing() {
    val nextEnabled = !_uiState.value.swingEnabled
    audioEngine.updateSwing(if (nextEnabled) 0.22f else 0f)
    _uiState.update { it.copy(swingEnabled = nextEnabled) }
  }

  fun toggleStep(barIndex: Int, stepIndex: Int, voice: DrumVoice) {
    val updated = _uiState.value.currentSequence.toggleStep(barIndex, stepIndex, voice)
    audioEngine.updateSequence(updated)
    _uiState.update { it.copy(currentSequence = updated) }
  }

  fun toggleMuteVoice(voice: DrumVoice) {
    val currentMuted = _uiState.value.mutedVoices
    val nextMuted = if (voice in currentMuted) currentMuted - voice else currentMuted + voice
    audioEngine.updateMutedVoices(nextMuted)
    _uiState.update { it.copy(mutedVoices = nextMuted) }
  }

  private fun handleCycleCompleted() {
    var promotedId: Long? = null
    var targetStyle: GrooveStyle? = null
    var targetComplexity: ComplexityLevel? = null
    var targetMeters: List<TimeSignature>? = null
    var targetSubPref: SubdivisionPreference? = null
    var targetMixed = false

    _uiState.update { state ->
      if (!state.continuousMode || state.loopedBarIndex != null) {
        state
      } else {
        val promoted = state.nextSequence
        promotedId = promoted.id
        targetStyle = state.style
        targetComplexity = state.complexity
        targetMeters = state.barTimeSignatures
        targetSubPref = state.subdivisionPreference
        targetMixed = state.mixedMetersEnabled
        state.copy(
          currentSequence = promoted,
          barTimeSignatures = promoted.bars.map { bar -> bar.timeSignature },
          barSubdivisions = promoted.bars.map { bar -> bar.subdivision },
        )
      }
    }

    val expectedId = promotedId ?: return
    val style = targetStyle ?: return
    val complexity = targetComplexity ?: return
    val meters = targetMeters ?: return
    val subPref = targetSubPref ?: return

    viewModelScope.launch(Dispatchers.Default) {
      val newUpcoming =
        generator.generateFourBarSequence(
          style = style,
          complexity = complexity,
          sequenceId = sequenceIdCounter.getAndIncrement(),
          barTimeSignatures = meters,
          subdivisionPreference = subPref,
          randomizeMeters = targetMixed,
        )
      _uiState.update { latest ->
        if (latest.currentSequence.id == expectedId && latest.continuousMode) {
          audioEngine.setNextSequence(newUpcoming)
          latest.copy(nextSequence = newUpcoming)
        } else {
          latest
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
