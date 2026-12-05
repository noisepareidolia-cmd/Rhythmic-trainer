package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BarPattern
import com.example.model.BarSubdivision
import com.example.model.DrumVoice
import com.example.model.PlaybackPosition
import com.example.model.RhythmSequence
import com.example.model.TimeSignature

@Composable
fun FourBarSequenceMatrix(
  sequence: RhythmSequence,
  isPlaying: Boolean,
  playbackPosition: PlaybackPosition,
  loopedBarIndex: Int?,
  mutedVoices: Set<DrumVoice>,
  onSetBarTimeSignature: (barIndex: Int, TimeSignature) -> Unit,
  onSetBarSubdivision: (barIndex: Int, BarSubdivision) -> Unit,
  onToggleBarLoop: (barIndex: Int) -> Unit,
  onRemoveBar: (barIndex: Int) -> Unit,
  onAddBar: () -> Unit,
  onToggleMuteVoice: (DrumVoice) -> Unit,
  onToggleStep: (barIndex: Int, stepIndex: Int, voice: DrumVoice) -> Unit,
) {
  val totalBars = sequence.bars.size

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    DrumMuteMixerStrip(
      mutedVoices = mutedVoices,
      onToggleMuteVoice = onToggleMuteVoice,
    )

    sequence.bars.forEach { bar ->
      val isBarActive = isPlaying && playbackPosition.barIndex == bar.barIndex
      val activeStep = if (isBarActive) playbackPosition.stepIndex else -1
      val isLoopedBar = loopedBarIndex == bar.barIndex
      val isDimmed = loopedBarIndex != null && !isLoopedBar

      BarPatternCard(
        bar = bar,
        canRemoveBar = totalBars > BarPattern.MIN_BARS,
        isBarActive = isBarActive,
        activeStep = activeStep,
        isLoopedBar = isLoopedBar,
        isDimmed = isDimmed,
        mutedVoices = mutedVoices,
        isFillBar = totalBars > 1 && bar.barIndex == totalBars - 1,
        onSelectTimeSignature = { meter -> onSetBarTimeSignature(bar.barIndex, meter) },
        onSelectSubdivision = { sub -> onSetBarSubdivision(bar.barIndex, sub) },
        onToggleBarLoop = { onToggleBarLoop(bar.barIndex) },
        onRemoveBar = { onRemoveBar(bar.barIndex) },
        onToggleMuteVoice = onToggleMuteVoice,
        onToggleStep = { stepIndex, voice -> onToggleStep(bar.barIndex, stepIndex, voice) },
      )
    }

    if (totalBars < BarPattern.MAX_BARS) {
      SketchCard(
        seed = 44 + totalBars,
        fillColor = MaterialTheme.colorScheme.surface,
        borderColor = MaterialTheme.colorScheme.outline,
        strokeWidth = 1.4.dp,
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 42.dp)
            .clickable(onClick = onAddBar)
            .testTag("add_bar_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_add_bar, totalBars),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun DrumMuteMixerStrip(
  mutedVoices: Set<DrumVoice>,
  onToggleMuteVoice: (DrumVoice) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    val voiceSpecs =
      listOf(
        DrumVoice.KICK to stringResource(R.string.voice_kick),
        DrumVoice.SNARE to stringResource(R.string.voice_snare),
        DrumVoice.HI_HAT to stringResource(R.string.voice_hat),
      )

    voiceSpecs.forEachIndexed { idx, (voice, label) ->
      val isMuted = voice in mutedVoices
      val fillColor =
        if (isMuted) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.primary
      val contentColor =
        if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant
        else MaterialTheme.colorScheme.onPrimary

      Box(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 38.dp)
            .pencilFrame(
              borderColor = MaterialTheme.colorScheme.outline,
              fillColor = fillColor,
              strokeWidth = if (isMuted) 1.2.dp else 1.7.dp,
              seed = 10 + idx,
              doubleStroke = !isMuted,
            )
            .clickable { onToggleMuteVoice(voice) }
            .testTag("mute_voice_${voice.name.lowercase()}"),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector =
              if (isMuted) Icons.AutoMirrored.Filled.VolumeOff
              else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = stringResource(R.string.cd_toggle_mute_voice, label),
            tint = contentColor,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isMuted) FontWeight.Normal else FontWeight.Bold,
            color = contentColor,
            textDecoration = if (isMuted) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun BarPatternCard(
  bar: BarPattern,
  canRemoveBar: Boolean,
  isBarActive: Boolean,
  activeStep: Int,
  isLoopedBar: Boolean,
  isDimmed: Boolean,
  mutedVoices: Set<DrumVoice>,
  isFillBar: Boolean,
  onSelectTimeSignature: (TimeSignature) -> Unit,
  onSelectSubdivision: (BarSubdivision) -> Unit,
  onToggleBarLoop: () -> Unit,
  onRemoveBar: () -> Unit,
  onToggleMuteVoice: (DrumVoice) -> Unit,
  onToggleStep: (stepIndex: Int, voice: DrumVoice) -> Unit,
) {
  var meterMenuExpanded by remember { mutableStateOf(false) }
  var subMenuExpanded by remember { mutableStateOf(false) }

  val cardBg =
    when {
      isLoopedBar || isBarActive -> MaterialTheme.colorScheme.surfaceContainerHigh
      else -> MaterialTheme.colorScheme.surface
    }
  val strokeWidth = if (isBarActive || isLoopedBar) 2.dp else 1.4.dp

  SketchCard(
    seed = 7 + bar.barIndex * 11,
    fillColor = cardBg,
    borderColor = MaterialTheme.colorScheme.outline,
    strokeWidth = strokeWidth,
    hatchFill = isLoopedBar,
    modifier =
      Modifier.fillMaxWidth()
        .alpha(if (isDimmed) 0.50f else 1f)
        .testTag("bar_card_${bar.barIndex + 1}"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(
            text = stringResource(R.string.bar_label, bar.barIndex + 1),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Box {
            Box(
              modifier =
                Modifier.heightIn(min = 28.dp)
                  .pencilFrame(
                    borderColor = MaterialTheme.colorScheme.outline,
                    fillColor = MaterialTheme.colorScheme.surface,
                    strokeWidth = 1.2.dp,
                    seed = 20 + bar.barIndex,
                    doubleStroke = false,
                  )
                  .clickable { meterMenuExpanded = true }
                  .testTag("bar_meter_button_${bar.barIndex + 1}"),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
              ) {
                Text(
                  text = bar.timeSignature.label,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                  imageVector = Icons.Filled.ArrowDropDown,
                  contentDescription = stringResource(R.string.cd_select_meter, bar.barIndex + 1),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(14.dp),
                )
              }
            }

            DropdownMenu(
              expanded = meterMenuExpanded,
              onDismissRequest = { meterMenuExpanded = false },
              modifier = Modifier.background(MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            ) {
              TimeSignature.entries.forEach { meter ->
                val beatsLabel = stringResource(R.string.beats_count, meter.beats)
                DropdownMenuItem(
                  text = {
                    Text(
                      text = "${meter.label} ($beatsLabel)",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (meter == bar.timeSignature) FontWeight.Bold else FontWeight.Normal,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  },
                  onClick = {
                    meterMenuExpanded = false
                    onSelectTimeSignature(meter)
                  },
                )
              }
            }
          }

          Box {
            val isTuple = bar.subdivision != BarSubdivision.STRAIGHT
            Box(
              modifier =
                Modifier.heightIn(min = 28.dp)
                  .pencilFrame(
                    borderColor = MaterialTheme.colorScheme.outline,
                    fillColor =
                      if (isTuple) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surface,
                    strokeWidth = 1.2.dp,
                    seed = 25 + bar.barIndex,
                    doubleStroke = false,
                  )
                  .clickable { subMenuExpanded = true }
                  .testTag("bar_subdivision_button_${bar.barIndex + 1}"),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
              ) {
                Text(
                  text = bar.subdivision.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color =
                    if (isTuple) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                  imageVector = Icons.Filled.ArrowDropDown,
                  contentDescription = stringResource(R.string.cd_select_subdivision, bar.barIndex + 1),
                  tint =
                    if (isTuple) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(14.dp),
                )
              }
            }

            DropdownMenu(
              expanded = subMenuExpanded,
              onDismissRequest = { subMenuExpanded = false },
              modifier = Modifier.background(MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            ) {
              BarSubdivision.entries.forEach { sub ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = sub.displayName,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (sub == bar.subdivision) FontWeight.Bold else FontWeight.Normal,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  },
                  onClick = {
                    subMenuExpanded = false
                    onSelectSubdivision(sub)
                  },
                )
              }
            }
          }

          if (isFillBar) {
            Text(
              text = stringResource(R.string.fill_tag),
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
              color = MaterialTheme.colorScheme.onPrimary,
              modifier =
                Modifier.background(MaterialTheme.colorScheme.primary)
                  .padding(horizontal = 4.dp, vertical = 1.dp),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Box(
            modifier =
              Modifier.heightIn(min = 28.dp)
                .pencilFrame(
                  borderColor = MaterialTheme.colorScheme.outline,
                  fillColor =
                    if (isLoopedBar) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface,
                  strokeWidth = 1.2.dp,
                  seed = 31 + bar.barIndex,
                  doubleStroke = isLoopedBar,
                )
                .clickable(onClick = onToggleBarLoop)
                .testTag("loop_bar_button_${bar.barIndex + 1}"),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.RepeatOne,
                contentDescription = stringResource(R.string.cd_toggle_bar_loop, bar.barIndex + 1),
                tint =
                  if (isLoopedBar) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text =
                  if (isLoopedBar) stringResource(R.string.label_looping_bar)
                  else stringResource(R.string.label_loop_bar),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color =
                  if (isLoopedBar) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          if (canRemoveBar) {
            Box(
              modifier =
                Modifier.heightIn(min = 28.dp)
                  .pencilFrame(
                    borderColor = MaterialTheme.colorScheme.outline,
                    fillColor = MaterialTheme.colorScheme.surface,
                    strokeWidth = 1.2.dp,
                    seed = 41 + bar.barIndex,
                    doubleStroke = false,
                  )
                  .clickable(onClick = onRemoveBar)
                  .testTag("remove_bar_button_${bar.barIndex + 1}"),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_remove_bar, bar.barIndex + 1),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(15.dp),
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Spacer(modifier = Modifier.width(34.dp))
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(if (bar.steps.size > 20) 2.dp else 4.dp),
        ) {
          val spb = bar.stepsPerBeat
          for (beat in 1..bar.timeSignature.beats) {
            val beatStart = (beat - 1) * spb
            val beatEnd = beat * spb
            val isCurrentBeat = activeStep in beatStart until beatEnd
            Text(
              text = "$beat",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 11.sp),
              fontWeight = if (isCurrentBeat) FontWeight.Bold else FontWeight.Normal,
              color =
                if (isCurrentBeat) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      VoiceStepRow(
        label = stringResource(R.string.voice_hat_short),
        voice = DrumVoice.HI_HAT,
        bar = bar,
        activeStep = activeStep,
        isMuted = DrumVoice.HI_HAT in mutedVoices,
        onToggleMuteVoice = { onToggleMuteVoice(DrumVoice.HI_HAT) },
        onToggleStep = onToggleStep,
      )
      VoiceStepRow(
        label = stringResource(R.string.voice_snare_short),
        voice = DrumVoice.SNARE,
        bar = bar,
        activeStep = activeStep,
        isMuted = DrumVoice.SNARE in mutedVoices,
        onToggleMuteVoice = { onToggleMuteVoice(DrumVoice.SNARE) },
        onToggleStep = onToggleStep,
      )
      VoiceStepRow(
        label = stringResource(R.string.voice_kick_short),
        voice = DrumVoice.KICK,
        bar = bar,
        activeStep = activeStep,
        isMuted = DrumVoice.KICK in mutedVoices,
        onToggleMuteVoice = { onToggleMuteVoice(DrumVoice.KICK) },
        onToggleStep = onToggleStep,
      )
    }
  }
}

@Composable
private fun VoiceStepRow(
  label: String,
  voice: DrumVoice,
  bar: BarPattern,
  activeStep: Int,
  isMuted: Boolean,
  onToggleMuteVoice: () -> Unit,
  onToggleStep: (stepIndex: Int, voice: DrumVoice) -> Unit,
) {
  val meter = bar.timeSignature
  val spb = bar.stepsPerBeat
  val beatSpacing = if (bar.steps.size > 20) 2.dp else 4.dp
  val subSpacing = if (bar.steps.size > 20) 1.dp else 2.dp

  Row(
    modifier = Modifier.fillMaxWidth().alpha(if (isMuted) 0.35f else 1f),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      textDecoration = if (isMuted) TextDecoration.LineThrough else TextDecoration.None,
      modifier =
        Modifier.width(34.dp)
          .clip(MaterialTheme.shapes.small)
          .clickable(onClick = onToggleMuteVoice)
          .padding(vertical = 1.dp),
    )

    Row(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(beatSpacing),
    ) {
      for (beat in 0 until meter.beats) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(subSpacing),
        ) {
          for (sub in 0 until spb) {
            val stepIdx = beat * spb + sub
            val isHit = voice in bar.steps[stepIdx]
            val isPlayhead = stepIdx == activeStep
            val isBeatStart = sub == 0

            SketchStepPad(
              voice = voice,
              isHit = isHit,
              isPlayhead = isPlayhead,
              isBeatStart = isBeatStart,
              onClick = { onToggleStep(stepIdx, voice) },
              modifier =
                Modifier.weight(1f)
                  .height(17.dp)
                  .testTag("step_${bar.barIndex}_${voice.name.lowercase()}_$stepIdx"),
            )
          }
        }
      }
    }
  }
}
