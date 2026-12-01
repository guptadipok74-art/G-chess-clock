package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PlayerSide
import com.example.ui.components.CenterControlBar
import com.example.ui.components.ClockPanel
import com.example.viewmodel.ChessClockViewModel

@Composable
fun ChessClockScreen(
    viewModel: ChessClockViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current

    DisposableEffect(view, uiState.settings.keepScreenOn, uiState.phase) {
        val shouldKeepOn = uiState.settings.keepScreenOn
        view.keepScreenOn = shouldKeepOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    var showSetTimeDialog by remember { mutableStateOf(false) }
    var adjustingSide by remember { mutableStateOf<PlayerSide?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        val isLandscape = maxWidth > maxHeight
        val topSide = uiState.topSide
        val bottomSide = uiState.bottomSide

        if (!isLandscape) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClockPanel(
                    playerState = uiState.stateFor(topSide),
                    preset = uiState.preset,
                    phase = uiState.phase,
                    isActive = uiState.activePlayer == topSide,
                    isFlagged = uiState.flaggedPlayer == topSide,
                    isWinnerByFlag = uiState.flaggedPlayer == topSide.opposite(),
                    isRotated180 = uiState.settings.rotateTopPlayer,
                    showMoves = uiState.settings.showMoves,
                    showTenthsUnder20s = uiState.settings.showTenthsUnder20s,
                    onTap = { viewModel.onPlayerTapped(topSide) },
                    onAdjustTimeClick = { adjustingSide = topSide },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )

                CenterControlBar(
                    phase = uiState.phase,
                    soundEnabled = uiState.settings.soundEnabled,
                    isVertical = false,
                    onPlayPauseClick = { viewModel.onPlayPauseClicked() },
                    onResetClick = { viewModel.onResetClicked() },
                    onSetTimeClick = {
                        viewModel.pauseIfRunning()
                        showSetTimeDialog = true
                    },
                    onSwapSidesClick = { viewModel.onSwapSides() },
                    onToggleSoundClick = { viewModel.toggleSound() }
                )

                ClockPanel(
                    playerState = uiState.stateFor(bottomSide),
                    preset = uiState.preset,
                    phase = uiState.phase,
                    isActive = uiState.activePlayer == bottomSide,
                    isFlagged = uiState.flaggedPlayer == bottomSide,
                    isWinnerByFlag = uiState.flaggedPlayer == bottomSide.opposite(),
                    isRotated180 = false,
                    showMoves = uiState.settings.showMoves,
                    showTenthsUnder20s = uiState.settings.showTenthsUnder20s,
                    onTap = { viewModel.onPlayerTapped(bottomSide) },
                    onAdjustTimeClick = { adjustingSide = bottomSide },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClockPanel(
                    playerState = uiState.stateFor(topSide),
                    preset = uiState.preset,
                    phase = uiState.phase,
                    isActive = uiState.activePlayer == topSide,
                    isFlagged = uiState.flaggedPlayer == topSide,
                    isWinnerByFlag = uiState.flaggedPlayer == topSide.opposite(),
                    isRotated180 = false,
                    showMoves = uiState.settings.showMoves,
                    showTenthsUnder20s = uiState.settings.showTenthsUnder20s,
                    onTap = { viewModel.onPlayerTapped(topSide) },
                    onAdjustTimeClick = { adjustingSide = topSide },
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                )

                CenterControlBar(
                    phase = uiState.phase,
                    soundEnabled = uiState.settings.soundEnabled,
                    isVertical = true,
                    onPlayPauseClick = { viewModel.onPlayPauseClicked() },
                    onResetClick = { viewModel.onResetClicked() },
                    onSetTimeClick = {
                        viewModel.pauseIfRunning()
                        showSetTimeDialog = true
                    },
                    onSwapSidesClick = { viewModel.onSwapSides() },
                    onToggleSoundClick = { viewModel.toggleSound() }
                )

                ClockPanel(
                    playerState = uiState.stateFor(bottomSide),
                    preset = uiState.preset,
                    phase = uiState.phase,
                    isActive = uiState.activePlayer == bottomSide,
                    isFlagged = uiState.flaggedPlayer == bottomSide,
                    isWinnerByFlag = uiState.flaggedPlayer == bottomSide.opposite(),
                    isRotated180 = false,
                    showMoves = uiState.settings.showMoves,
                    showTenthsUnder20s = uiState.settings.showTenthsUnder20s,
                    onTap = { viewModel.onPlayerTapped(bottomSide) },
                    onAdjustTimeClick = { adjustingSide = bottomSide },
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                )
            }
        }
    }

    if (showSetTimeDialog) {
        SetTimeDialog(
            initialMillis = uiState.preset.white.baseTimeMillis,
            onConfirm = { h, m, s ->
                viewModel.setCustomTime(h, m, s)
                showSetTimeDialog = false
            },
            onDismiss = { showSetTimeDialog = false }
        )
    }

    adjustingSide?.let { side ->
        AdjustTimeDialog(
            side = side,
            initialRemainingMillis = uiState.stateFor(side).remainingMillis,
            onConfirm = { newMillis ->
                viewModel.adjustPlayerTime(side, newMillis)
                adjustingSide = null
            },
            onDismiss = { adjustingSide = null }
        )
    }
}
