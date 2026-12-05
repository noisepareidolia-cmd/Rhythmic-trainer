package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BarSubdivision
import com.example.model.ComplexityLevel
import com.example.model.DrumVoice
import com.example.model.GrooveStyle
import com.example.model.SubdivisionPreference
import com.example.model.TimeSignature

@Composable
fun PulseGridScreen(
  uiState: PulseGridUiState,
  onTogglePlayPause: () -> Unit,
  onRegenerateNow: () -> Unit,
  onRerollUpcoming: () -> Unit,
  onAdjustBpm: (Int) -> Unit,
  onSetBpm: (Int) -> Unit,
  onTapTempo: () -> Unit,
  onSelectStyle: (GrooveStyle) -> Unit,
  onSelectComplexity: (ComplexityLevel) -> Unit,
  onSelectSubdivisionPreference: (SubdivisionPreference) -> Unit,
  onToggleContinuous: () -> Unit,
  onToggleMixedMeters: () -> Unit,
  onSetBarTimeSignature: (barIndex: Int, TimeSignature) -> Unit,
  onSetBarSubdivision: (barIndex: Int, BarSubdivision) -> Unit,
  onToggleBarLoop: (barIndex: Int) -> Unit,
  onClearBarLoop: () -> Unit,
  onRemoveBar: (barIndex: Int) -> Unit,
  onAddBar: () -> Unit,
  onToggleMuteVoice: (DrumVoice) -> Unit,
  onToggleClick: () -> Unit,
  onToggleSwing: () -> Unit,
  onToggleStep: (barIndex: Int, stepIndex: Int, voice: DrumVoice) -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .sketchPaperBackground(
          paperColor = MaterialTheme.colorScheme.background,
          lineColor = MaterialTheme.colorScheme.outlineVariant,
        )
  ) {
    val isWideScreen = maxWidth >= 720.dp

    if (isWideScreen) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(
          modifier =
            Modifier.width(340.dp)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StudioHeader(uiState = uiState)
          TransportConsoleCard(
            uiState = uiState,
            onTogglePlayPause = onTogglePlayPause,
            onRegenerateNow = onRegenerateNow,
            onAdjustBpm = onAdjustBpm,
            onSetBpm = onSetBpm,
            onTapTempo = onTapTempo,
            onToggleContinuous = onToggleContinuous,
            onToggleMixedMeters = onToggleMixedMeters,
            onToggleClick = onToggleClick,
            onToggleSwing = onToggleSwing,
            onToggleBarLoop = onToggleBarLoop,
          )
          StyleAndComplexitySpoilers(
            selectedStyle = uiState.style,
            selectedComplexity = uiState.complexity,
            selectedSubdivision = uiState.subdivisionPreference,
            onSelectStyle = onSelectStyle,
            onSelectComplexity = onSelectComplexity,
            onSelectSubdivisionPreference = onSelectSubdivisionPreference,
          )
          UpcomingPreviewCard(
            uiState = uiState,
            onRerollUpcoming = onRerollUpcoming,
            onClearBarLoop = onClearBarLoop,
          )
        }

        Column(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FourBarSequenceMatrix(
            sequence = uiState.currentSequence,
            isPlaying = uiState.isPlaying,
            playbackPosition = uiState.playbackPosition,
            loopedBarIndex = uiState.loopedBarIndex,
            mutedVoices = uiState.mutedVoices,
            onSetBarTimeSignature = onSetBarTimeSignature,
            onSetBarSubdivision = onSetBarSubdivision,
            onToggleBarLoop = onToggleBarLoop,
            onRemoveBar = onRemoveBar,
            onAddBar = onAddBar,
            onToggleMuteVoice = onToggleMuteVoice,
            onToggleStep = onToggleStep,
          )
        }
      }
    } else {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StudioHeader(uiState = uiState)
          TransportConsoleCard(
            uiState = uiState,
            onTogglePlayPause = onTogglePlayPause,
            onRegenerateNow = onRegenerateNow,
            onAdjustBpm = onAdjustBpm,
            onSetBpm = onSetBpm,
            onTapTempo = onTapTempo,
            onToggleContinuous = onToggleContinuous,
            onToggleMixedMeters = onToggleMixedMeters,
            onToggleClick = onToggleClick,
            onToggleSwing = onToggleSwing,
            onToggleBarLoop = onToggleBarLoop,
          )
          StyleAndComplexitySpoilers(
            selectedStyle = uiState.style,
            selectedComplexity = uiState.complexity,
            selectedSubdivision = uiState.subdivisionPreference,
            onSelectStyle = onSelectStyle,
            onSelectComplexity = onSelectComplexity,
            onSelectSubdivisionPreference = onSelectSubdivisionPreference,
          )
          FourBarSequenceMatrix(
            sequence = uiState.currentSequence,
            isPlaying = uiState.isPlaying,
            playbackPosition = uiState.playbackPosition,
            loopedBarIndex = uiState.loopedBarIndex,
            mutedVoices = uiState.mutedVoices,
            onSetBarTimeSignature = onSetBarTimeSignature,
            onSetBarSubdivision = onSetBarSubdivision,
            onToggleBarLoop = onToggleBarLoop,
            onRemoveBar = onRemoveBar,
            onAddBar = onAddBar,
            onToggleMuteVoice = onToggleMuteVoice,
            onToggleStep = onToggleStep,
          )
          UpcomingPreviewCard(
            uiState = uiState,
            onRerollUpcoming = onRerollUpcoming,
            onClearBarLoop = onClearBarLoop,
          )
        }
      }
    }
  }
}

@Composable
private fun StudioHeader(uiState: PulseGridUiState) {
  val barCount = uiState.currentSequence.bars.size
  val activeBarIdx = uiState.playbackPosition.barIndex.coerceIn(0, barCount - 1)
  val activeBar = uiState.currentSequence.bars[activeBarIdx]
  val loopedIdx = uiState.loopedBarIndex?.coerceIn(0, barCount - 1)

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val ink = MaterialTheme.colorScheme.outline
      Canvas(modifier = Modifier.size(10.dp)) {
        drawCircle(
          color = ink,
          radius = size.minDimension / 2f,
          style =
            if (uiState.isPlaying) androidx.compose.ui.graphics.drawscope.Fill
            else androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx()),
        )
      }
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 26.sp),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text =
            when {
              loopedIdx != null ->
                stringResource(
                  R.string.subtitle_bar_loop,
                  loopedIdx + 1,
                  uiState.currentSequence.bars[loopedIdx].timeSignature.label,
                )
              uiState.continuousMode -> stringResource(R.string.subtitle_continuous, barCount)
              else -> stringResource(R.string.subtitle_loop, barCount)
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    SketchCard(
      seed = 2,
      fillColor = MaterialTheme.colorScheme.surface,
      borderColor = MaterialTheme.colorScheme.outline,
      strokeWidth = 1.3.dp,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text =
            if (loopedIdx != null) "${stringResource(R.string.label_bar)} ${loopedIdx + 1}"
            else "${stringResource(R.string.label_bar)} ${activeBarIdx + 1}/$barCount",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        SketchPencilDivider(modifier = Modifier.width(1.dp).height(14.dp))
        Text(
          text = "${stringResource(R.string.label_beat)} ${uiState.playbackPosition.beatIndex + 1}/${activeBar.timeSignature.beats}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun TransportConsoleCard(
  uiState: PulseGridUiState,
  onTogglePlayPause: () -> Unit,
  onRegenerateNow: () -> Unit,
  onAdjustBpm: (Int) -> Unit,
  onSetBpm: (Int) -> Unit,
  onTapTempo: () -> Unit,
  onToggleContinuous: () -> Unit,
  onToggleMixedMeters: () -> Unit,
  onToggleClick: () -> Unit,
  onToggleSwing: () -> Unit,
  onToggleBarLoop: (Int) -> Unit,
) {
  val barCount = uiState.currentSequence.bars.size
  val ink = MaterialTheme.colorScheme.outline

  SketchCard(
    seed = 5,
    fillColor = MaterialTheme.colorScheme.surface,
    borderColor = ink,
    strokeWidth = 1.6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        for (barIdx in 0 until barCount) {
          val isActiveBar = uiState.isPlaying && uiState.playbackPosition.barIndex == barIdx
          val isLoopedBar = uiState.loopedBarIndex == barIdx
          Box(
            modifier =
              Modifier.weight(1f)
                .height(6.dp)
                .pencilFrame(
                  borderColor = ink,
                  fillColor =
                    when {
                      isLoopedBar || isActiveBar -> ink
                      else -> MaterialTheme.colorScheme.surface
                    },
                  strokeWidth = 1.1.dp,
                  seed = 8 + barIdx,
                  doubleStroke = false,
                  hatchFill = !isActiveBar && !isLoopedBar,
                )
                .clickable { onToggleBarLoop(barIdx) }
                .testTag("phrase_bar_pill_${barIdx + 1}"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${uiState.bpm}",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 26.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("bpm_value_text"),
          )
          Text(
            text = stringResource(R.string.label_bpm),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp),
          )
        }

        Slider(
          value = uiState.bpm.toFloat(),
          onValueChange = { onSetBpm(it.toInt()) },
          valueRange = 50f..220f,
          modifier = Modifier.weight(1f).height(26.dp).testTag("bpm_slider"),
          colors =
            SliderDefaults.colors(
              thumbColor = ink,
              activeTrackColor = ink,
              inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )

        SketchCompactIconButton(
          icon = Icons.Filled.Remove,
          contentDescription = stringResource(R.string.cd_decrease_bpm),
          seed = 61,
          onClick = { onAdjustBpm(-5) },
          modifier = Modifier.testTag("decrease_bpm_button"),
        )
        SketchCompactIconButton(
          icon = Icons.Filled.Add,
          contentDescription = stringResource(R.string.cd_increase_bpm),
          seed = 62,
          onClick = { onAdjustBpm(5) },
          modifier = Modifier.testTag("increase_bpm_button"),
        )

        Box(
          modifier =
            Modifier.heightIn(min = 34.dp)
              .pencilFrame(
                borderColor = ink,
                fillColor = MaterialTheme.colorScheme.surface,
                strokeWidth = 1.3.dp,
                seed = 63,
                doubleStroke = false,
              )
              .clickable(onClick = onTapTempo)
              .testTag("tap_tempo_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.TouchApp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(R.string.action_tap_tempo),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.weight(1.2f)
              .height(42.dp)
              .pencilFrame(
                borderColor = ink,
                fillColor = ink,
                strokeWidth = 1.8.dp,
                seed = 71,
                doubleStroke = true,
              )
              .clickable(onClick = onTogglePlayPause)
              .testTag("play_pause_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (uiState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = stringResource(R.string.cd_play_pause),
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text =
                if (uiState.isPlaying) stringResource(R.string.action_pause)
                else stringResource(R.string.action_play),
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          }
        }

        Box(
          modifier =
            Modifier.weight(1f)
              .height(42.dp)
              .pencilFrame(
                borderColor = ink,
                fillColor = MaterialTheme.colorScheme.surface,
                strokeWidth = 1.5.dp,
                seed = 72,
                doubleStroke = true,
                hatchFill = true,
              )
              .clickable(onClick = onRegenerateNow)
              .testTag("new_pattern_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Shuffle,
              contentDescription = stringResource(R.string.cd_regenerate),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = stringResource(R.string.action_new_pattern),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        SketchTogglePill(
          label =
            if (uiState.continuousMode) stringResource(R.string.mode_continuous)
            else stringResource(R.string.mode_loop),
          selected = uiState.continuousMode,
          icon = if (uiState.continuousMode) Icons.Filled.AllInclusive else Icons.Filled.Lock,
          seed = 81,
          onClick = onToggleContinuous,
          modifier = Modifier.weight(1f).testTag("continuous_toggle_button"),
        )

        SketchTogglePill(
          label = stringResource(R.string.label_mixed_meters),
          selected = uiState.mixedMetersEnabled,
          icon = Icons.Filled.Tune,
          seed = 82,
          onClick = onToggleMixedMeters,
          modifier = Modifier.weight(1f).testTag("mixed_meters_toggle_button"),
        )

        SketchTogglePill(
          label = stringResource(R.string.label_click),
          selected = uiState.clickEnabled,
          icon =
            if (uiState.clickEnabled) Icons.Filled.NotificationsActive
            else Icons.Filled.NotificationsOff,
          seed = 83,
          onClick = onToggleClick,
          modifier = Modifier.weight(1f).testTag("click_toggle_button"),
        )

        SketchTogglePill(
          label = stringResource(R.string.label_swing),
          selected = uiState.swingEnabled,
          icon = Icons.Filled.GraphicEq,
          seed = 84,
          onClick = onToggleSwing,
          modifier = Modifier.weight(1f).testTag("swing_toggle_button"),
        )
      }
    }
  }
}

@Composable
private fun SketchCompactIconButton(
  icon: ImageVector,
  contentDescription: String,
  seed: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .size(34.dp)
        .pencilFrame(
          borderColor = MaterialTheme.colorScheme.outline,
          fillColor = MaterialTheme.colorScheme.surface,
          strokeWidth = 1.3.dp,
          seed = seed,
          doubleStroke = false,
        )
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun SketchTogglePill(
  label: String,
  selected: Boolean,
  icon: ImageVector,
  seed: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fillColor =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surface
  val contentColor =
    if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurfaceVariant

  Box(
    modifier =
      modifier
        .heightIn(min = 32.dp)
        .pencilFrame(
          borderColor = MaterialTheme.colorScheme.outline,
          fillColor = fillColor,
          strokeWidth = if (selected) 1.5.dp else 1.1.dp,
          seed = seed,
          doubleStroke = selected,
        )
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleAndComplexitySpoilers(
  selectedStyle: GrooveStyle,
  selectedComplexity: ComplexityLevel,
  selectedSubdivision: SubdivisionPreference,
  onSelectStyle: (GrooveStyle) -> Unit,
  onSelectComplexity: (ComplexityLevel) -> Unit,
  onSelectSubdivisionPreference: (SubdivisionPreference) -> Unit,
) {
  var styleExpanded by rememberSaveable { mutableStateOf(false) }
  var complexityExpanded by rememberSaveable { mutableStateOf(false) }
  var subdivisionExpanded by rememberSaveable { mutableStateOf(false) }
  val ink = MaterialTheme.colorScheme.outline

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      SpoilerHeaderButton(
        label = stringResource(R.string.label_style_spoiler, selectedStyle.displayName),
        expanded = styleExpanded,
        contentDescription = stringResource(R.string.cd_toggle_style_spoiler),
        seed = 91,
        onClick = { styleExpanded = !styleExpanded },
        modifier = Modifier.weight(1f).testTag("style_spoiler_button"),
      )

      SpoilerHeaderButton(
        label = stringResource(R.string.label_complexity_spoiler, selectedComplexity.displayName),
        expanded = complexityExpanded,
        contentDescription = stringResource(R.string.cd_toggle_complexity_spoiler),
        seed = 92,
        onClick = { complexityExpanded = !complexityExpanded },
        modifier = Modifier.weight(1f).testTag("complexity_spoiler_button"),
      )

      SpoilerHeaderButton(
        label = stringResource(R.string.label_subdivision_spoiler, selectedSubdivision.displayName),
        expanded = subdivisionExpanded,
        contentDescription = stringResource(R.string.cd_toggle_subdivision_spoiler),
        seed = 93,
        onClick = { subdivisionExpanded = !subdivisionExpanded },
        modifier = Modifier.weight(1f).testTag("subdivision_spoiler_button"),
      )
    }

    AnimatedVisibility(
      visible = styleExpanded,
      enter = expandVertically(),
      exit = shrinkVertically(),
    ) {
      SketchCard(
        seed = 95,
        fillColor = MaterialTheme.colorScheme.surface,
        borderColor = ink,
        strokeWidth = 1.5.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.label_style_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GrooveStyle.entries.forEachIndexed { idx, style ->
              val isSelected = style == selectedStyle
              Box(
                modifier =
                  Modifier.minimumInteractiveComponentSize()
                    .pencilFrame(
                      borderColor = ink,
                      fillColor =
                        if (isSelected) ink
                        else MaterialTheme.colorScheme.surface,
                      strokeWidth = if (isSelected) 1.6.dp else 1.2.dp,
                      seed = 100 + idx,
                      doubleStroke = isSelected,
                    )
                    .clickable { onSelectStyle(style) }
                    .testTag("style_chip_${style.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = style.displayName,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
              }
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = complexityExpanded,
      enter = expandVertically(),
      exit = shrinkVertically(),
    ) {
      SketchCard(
        seed = 96,
        fillColor = MaterialTheme.colorScheme.surface,
        borderColor = ink,
        strokeWidth = 1.5.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.label_complexity_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ComplexityLevel.entries.forEachIndexed { idx, level ->
              val isSelected = level == selectedComplexity
              Box(
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .pencilFrame(
                      borderColor = ink,
                      fillColor =
                        if (isSelected) ink
                        else MaterialTheme.colorScheme.surface,
                      strokeWidth = if (isSelected) 1.6.dp else 1.2.dp,
                      seed = 120 + idx,
                      doubleStroke = isSelected,
                    )
                    .clickable { onSelectComplexity(level) }
                    .testTag("complexity_chip_${level.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = level.displayName,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                )
              }
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = subdivisionExpanded,
      enter = expandVertically(),
      exit = shrinkVertically(),
    ) {
      SketchCard(
        seed = 97,
        fillColor = MaterialTheme.colorScheme.surface,
        borderColor = ink,
        strokeWidth = 1.5.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = stringResource(R.string.label_subdivision_section),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SubdivisionPreference.entries.forEachIndexed { idx, pref ->
              val isSelected = pref == selectedSubdivision
              Box(
                modifier =
                  Modifier.weight(1f)
                    .minimumInteractiveComponentSize()
                    .pencilFrame(
                      borderColor = ink,
                      fillColor =
                        if (isSelected) ink
                        else MaterialTheme.colorScheme.surface,
                      strokeWidth = if (isSelected) 1.6.dp else 1.2.dp,
                      seed = 130 + idx,
                      doubleStroke = isSelected,
                    )
                    .clickable { onSelectSubdivisionPreference(pref) }
                    .testTag("subdivision_chip_${pref.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = pref.displayName,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SpoilerHeaderButton(
  label: String,
  expanded: Boolean,
  contentDescription: String,
  seed: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ink = MaterialTheme.colorScheme.outline
  val fillColor =
    if (expanded) MaterialTheme.colorScheme.surfaceContainerHigh
    else MaterialTheme.colorScheme.surface

  Box(
    modifier =
      modifier
        .heightIn(min = 38.dp)
        .pencilFrame(
          borderColor = ink,
          fillColor = fillColor,
          strokeWidth = if (expanded) 1.7.dp else 1.3.dp,
          seed = seed,
          doubleStroke = expanded,
        )
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun UpcomingPreviewCard(
  uiState: PulseGridUiState,
  onRerollUpcoming: () -> Unit,
  onClearBarLoop: () -> Unit,
) {
  val barCount = uiState.currentSequence.bars.size
  val loopedIdx = uiState.loopedBarIndex?.coerceIn(0, barCount - 1)
  val ink = MaterialTheme.colorScheme.outline

  SketchCard(
    seed = 135,
    fillColor = MaterialTheme.colorScheme.surface,
    borderColor = ink,
    strokeWidth = 1.3.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
      ) {
        Text(
          text =
            when {
              loopedIdx != null ->
                stringResource(
                  R.string.status_looping_single_bar,
                  loopedIdx + 1,
                  uiState.currentSequence.bars[loopedIdx].timeSignature.label,
                )
              uiState.continuousMode ->
                stringResource(
                  R.string.status_next_queued,
                  uiState.nextSequence.style.displayName,
                  uiState.nextSequence.complexity.displayName,
                )
              else -> stringResource(R.string.status_holding)
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            uiState.nextSequence.bars.joinToString(" • ") {
              "${it.timeSignature.label}(${it.subdivision.shortLabel})"
            },
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.width(6.dp))

      if (loopedIdx != null) {
        Box(
          modifier =
            Modifier.heightIn(min = 34.dp)
              .pencilFrame(
                borderColor = ink,
                fillColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeWidth = 1.3.dp,
                seed = 141,
                doubleStroke = false,
              )
              .clickable(onClick = onClearBarLoop)
              .testTag("exit_bar_loop_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = stringResource(R.string.action_exit_bar_loop, barCount),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      } else {
        SketchCompactIconButton(
          icon = Icons.Filled.Refresh,
          contentDescription = stringResource(R.string.cd_regenerate),
          seed = 142,
          onClick = onRerollUpcoming,
          modifier = Modifier.testTag("reroll_upcoming_button"),
        )
      }
    }
  }
}
