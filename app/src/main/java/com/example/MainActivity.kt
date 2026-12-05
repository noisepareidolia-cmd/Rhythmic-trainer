package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.PulseGridScreen
import com.example.ui.RhythmViewModel
import com.example.ui.theme.PulseGridTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
    )
    setContent {
      PulseGridTheme {
        val viewModel: RhythmViewModel = viewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        Scaffold(
          modifier = Modifier.fillMaxSize(),
          contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
          PulseGridScreen(
            uiState = uiState,
            onTogglePlayPause = viewModel::togglePlayPause,
            onRegenerateNow = viewModel::regenerateNow,
            onRerollUpcoming = viewModel::rerollUpcoming,
            onAdjustBpm = viewModel::adjustBpm,
            onSetBpm = viewModel::setBpm,
            onTapTempo = viewModel::tapTempo,
            onSelectStyle = viewModel::selectStyle,
            onSelectComplexity = viewModel::selectComplexity,
            onSelectSubdivisionPreference = viewModel::selectSubdivisionPreference,
            onToggleContinuous = viewModel::toggleContinuousMode,
            onToggleMixedMeters = viewModel::toggleMixedMeters,
            onSetBarTimeSignature = viewModel::setBarTimeSignature,
            onSetBarSubdivision = viewModel::setBarSubdivision,
            onToggleBarLoop = viewModel::toggleBarLoop,
            onClearBarLoop = viewModel::clearBarLoop,
            onRemoveBar = viewModel::removeBar,
            onAddBar = viewModel::addBar,
            onToggleMuteVoice = viewModel::toggleMuteVoice,
            onToggleClick = viewModel::toggleClick,
            onToggleSwing = viewModel::toggleSwing,
            onToggleStep = viewModel::toggleStep,
            modifier = Modifier.padding(innerPadding),
          )
        }
      }
    }
  }
}
