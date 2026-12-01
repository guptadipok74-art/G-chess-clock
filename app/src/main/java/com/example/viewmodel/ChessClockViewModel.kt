package com.example.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.ClockAudioEngine
import com.example.audio.ClockFeedback
import com.example.data.ClockPreferencesRepository
import com.example.data.ClockPreferencesStore
import com.example.model.ClockPhase
import com.example.model.ClockSettings
import com.example.model.ClockUiState
import com.example.model.DefaultTimePresets
import com.example.model.IncrementType
import com.example.model.PlayerClockState
import com.example.model.PlayerSide
import com.example.model.PlayerTimeSpec
import com.example.model.TimeCategory
import com.example.model.TimeControlPreset
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ChessClockViewModel(
    private val preferencesStore: ClockPreferencesStore,
    private val feedback: ClockFeedback,
    private val timeMillisProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val autoStartLoop: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClockUiState())
    val uiState: StateFlow<ClockUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var lastTickRealtimeMs: Long = 0L

    init {
        viewModelScope.launch {
            val stored = preferencesStore.configFlow.first()
            val savedMs = stored.customBaseTimeMillis?.takeIf { it >= 1_000L }
            _uiState.update { current ->
                if (savedMs != null && !current.hasGameStarted) {
                    val customSpec = PlayerTimeSpec(baseTimeMillis = savedMs, incrementMillis = 0L)
                    val customPreset = TimeControlPreset(
                        id = "custom_base_time",
                        name = "Custom",
                        category = TimeCategory.CUSTOM,
                        incrementType = IncrementType.FISCHER,
                        white = customSpec,
                        black = customSpec,
                        isCustom = true
                    )
                    current.copy(
                        preset = customPreset,
                        whiteState = PlayerClockState(
                            side = PlayerSide.WHITE,
                            remainingMillis = savedMs
                        ),
                        blackState = PlayerClockState(
                            side = PlayerSide.BLACK,
                            remainingMillis = savedMs
                        ),
                        settings = stored.settings,
                        customPresets = stored.customPresets
                    )
                } else {
                    current.copy(
                        settings = stored.settings,
                        customPresets = stored.customPresets
                    )
                }
            }
        }
    }

    fun onPlayerTapped(tappedSide: PlayerSide) {
        val current = _uiState.value
        when (current.phase) {
            ClockPhase.READY -> {
                val startingSide = tappedSide.opposite()
                startSide(startingSide)
            }
            ClockPhase.RUNNING -> {
                if (current.activePlayer != tappedSide) return
                completeTurnAndSwitch(tappedSide)
            }
            ClockPhase.PAUSED, ClockPhase.FLAGGED -> Unit
        }
    }

    fun onPlayPauseClicked() {
        val current = _uiState.value
        when (current.phase) {
            ClockPhase.READY -> {
                startSide(PlayerSide.WHITE)
            }
            ClockPhase.RUNNING -> {
                applyElapsedToActivePlayer()
                if (_uiState.value.phase == ClockPhase.RUNNING) {
                    stopTicker()
                    _uiState.update { it.copy(phase = ClockPhase.PAUSED) }
                }
            }
            ClockPhase.PAUSED -> {
                val active = current.activePlayer ?: PlayerSide.WHITE
                _uiState.update { it.copy(phase = ClockPhase.RUNNING, activePlayer = active) }
                lastTickRealtimeMs = timeMillisProvider()
                startTicker()
            }
            ClockPhase.FLAGGED -> Unit
        }
    }

    fun onResetClicked() {
        stopTicker()
        _uiState.update { state ->
            state.copy(
                phase = ClockPhase.READY,
                activePlayer = null,
                flaggedPlayer = null,
                whiteState = PlayerClockState(
                    side = PlayerSide.WHITE,
                    remainingMillis = state.preset.white.baseTimeMillis
                ),
                blackState = PlayerClockState(
                    side = PlayerSide.BLACK,
                    remainingMillis = state.preset.black.baseTimeMillis
                )
            )
        }
    }

    fun onSwapSides() {
        _uiState.update { state ->
            state.copy(topSide = state.topSide.opposite())
        }
    }

    fun setCustomTime(hours: Int, minutes: Int, seconds: Int) {
        val safeHours = hours.coerceIn(0, 23)
        val safeMinutes = minutes.coerceIn(0, 59)
        val safeSeconds = seconds.coerceIn(0, 59)
        val totalMillis = ((safeHours * 3600L) + (safeMinutes * 60L) + safeSeconds) * 1_000L
        val clampedMillis = totalMillis.coerceAtLeast(1_000L)

        stopTicker()
        val spec = PlayerTimeSpec(baseTimeMillis = clampedMillis, incrementMillis = 0L)
        val customPreset = TimeControlPreset(
            id = "custom_base_time",
            name = "Custom",
            category = TimeCategory.CUSTOM,
            incrementType = IncrementType.FISCHER,
            white = spec,
            black = spec,
            isCustom = true
        )
        _uiState.update { state ->
            state.copy(
                preset = customPreset,
                phase = ClockPhase.READY,
                activePlayer = null,
                flaggedPlayer = null,
                whiteState = PlayerClockState(
                    side = PlayerSide.WHITE,
                    remainingMillis = clampedMillis
                ),
                blackState = PlayerClockState(
                    side = PlayerSide.BLACK,
                    remainingMillis = clampedMillis
                )
            )
        }
        viewModelScope.launch {
            preferencesStore.saveCustomBaseTimeMillis(clampedMillis)
        }
    }

    fun selectPreset(preset: TimeControlPreset) {
        stopTicker()
        _uiState.update { state ->
            state.copy(
                preset = preset,
                phase = ClockPhase.READY,
                activePlayer = null,
                flaggedPlayer = null,
                whiteState = PlayerClockState(
                    side = PlayerSide.WHITE,
                    remainingMillis = preset.white.baseTimeMillis
                ),
                blackState = PlayerClockState(
                    side = PlayerSide.BLACK,
                    remainingMillis = preset.black.baseTimeMillis
                )
            )
        }
        viewModelScope.launch {
            preferencesStore.saveSelectedPresetId(preset.id)
        }
    }

    fun createCustomPreset(
        name: String,
        incrementType: IncrementType,
        whiteMinutes: Int,
        whiteSeconds: Int,
        whiteIncrementSeconds: Int,
        blackMinutes: Int,
        blackSeconds: Int,
        blackIncrementSeconds: Int,
        isAsymmetric: Boolean
    ) {
        val whiteBaseMs = ((whiteMinutes * 60L) + whiteSeconds).coerceAtLeast(5L) * 1000L
        val whiteIncMs = whiteIncrementSeconds.coerceAtLeast(0) * 1000L
        val whiteSpec = PlayerTimeSpec(whiteBaseMs, whiteIncMs)
        val blackSpec = if (isAsymmetric) {
            val blackBaseMs = ((blackMinutes * 60L) + blackSeconds).coerceAtLeast(5L) * 1000L
            val blackIncMs = blackIncrementSeconds.coerceAtLeast(0) * 1000L
            PlayerTimeSpec(blackBaseMs, blackIncMs)
        } else {
            whiteSpec
        }

        val resolvedName = name.trim().ifEmpty {
            val baseM = whiteBaseMs / 60_000L
            val baseS = (whiteBaseMs % 60_000L) / 1000L
            val baseLabel = if (baseS == 0L) "$baseM" else "${baseM}m${baseS}s"
            val incLabel = when (incrementType) {
                IncrementType.FISCHER -> "+$whiteIncrementSeconds"
                IncrementType.SIMPLE_DELAY -> "d$whiteIncrementSeconds"
                IncrementType.BRONSTEIN -> "b$whiteIncrementSeconds"
            }
            "Custom $baseLabel$incLabel"
        }

        val newPreset = TimeControlPreset(
            id = "custom_${UUID.randomUUID()}",
            name = resolvedName,
            category = TimeCategory.CUSTOM,
            incrementType = incrementType,
            white = whiteSpec,
            black = blackSpec,
            isCustom = true
        )

        val updatedCustom = listOf(newPreset) + _uiState.value.customPresets
        _uiState.update { it.copy(customPresets = updatedCustom) }
        selectPreset(newPreset)
        viewModelScope.launch {
            preferencesStore.saveCustomPresets(updatedCustom)
        }
    }

    fun deleteCustomPreset(presetId: String) {
        val updatedCustom = _uiState.value.customPresets.filterNot { it.id == presetId }
        _uiState.update { it.copy(customPresets = updatedCustom) }
        if (_uiState.value.preset.id == presetId) {
            selectPreset(DefaultTimePresets.defaultPreset)
        }
        viewModelScope.launch {
            preferencesStore.saveCustomPresets(updatedCustom)
        }
    }

    fun adjustPlayerTime(side: PlayerSide, newRemainingMillis: Long) {
        val clamped = newRemainingMillis.coerceIn(1_000L, 10 * 60 * 60_000L)
        _uiState.update { state ->
            if (state.phase == ClockPhase.RUNNING) return@update state
            val wasFlagged = state.phase == ClockPhase.FLAGGED
            val updatedPlayer = state.stateFor(side).copy(
                remainingMillis = clamped,
                turnStartRemainingMillis = clamped
            )
            val nextPhase = if (wasFlagged && state.flaggedPlayer == side) ClockPhase.PAUSED else state.phase
            val nextFlagged = if (wasFlagged && state.flaggedPlayer == side) null else state.flaggedPlayer
            if (side == PlayerSide.WHITE) {
                state.copy(
                    phase = nextPhase,
                    flaggedPlayer = nextFlagged,
                    activePlayer = state.activePlayer ?: side,
                    whiteState = updatedPlayer
                )
            } else {
                state.copy(
                    phase = nextPhase,
                    flaggedPlayer = nextFlagged,
                    activePlayer = state.activePlayer ?: side,
                    blackState = updatedPlayer
                )
            }
        }
    }

    fun toggleSound() {
        updateSettings(_uiState.value.settings.copy(soundEnabled = !_uiState.value.settings.soundEnabled))
    }

    fun updateSettings(newSettings: ClockSettings) {
        _uiState.update { it.copy(settings = newSettings) }
        viewModelScope.launch {
            preferencesStore.saveSettings(newSettings)
        }
    }

    fun pauseIfRunning() {
        if (_uiState.value.phase == ClockPhase.RUNNING) {
            onPlayPauseClicked()
        }
    }

    private fun startSide(startingSide: PlayerSide) {
        val current = _uiState.value
        val spec = current.preset.specFor(startingSide)
        val initialDelay = if (current.preset.incrementType == IncrementType.SIMPLE_DELAY) {
            spec.incrementMillis
        } else {
            0L
        }
        _uiState.update { state ->
            val updatedStarting = state.stateFor(startingSide).copy(
                activeDelayMillis = initialDelay,
                turnStartRemainingMillis = state.stateFor(startingSide).remainingMillis
            )
            val withUpdatedPlayer = if (startingSide == PlayerSide.WHITE) {
                state.copy(whiteState = updatedStarting)
            } else {
                state.copy(blackState = updatedStarting)
            }
            withUpdatedPlayer.copy(
                phase = ClockPhase.RUNNING,
                activePlayer = startingSide
            )
        }
        feedback.playTap(
            soundEnabled = current.settings.soundEnabled,
            hapticsEnabled = current.settings.hapticsEnabled
        )
        lastTickRealtimeMs = timeMillisProvider()
        startTicker()
    }

    private fun completeTurnAndSwitch(finishedSide: PlayerSide) {
        applyElapsedToActivePlayer()
        val afterTick = _uiState.value
        if (afterTick.phase != ClockPhase.RUNNING) return

        val nextSide = finishedSide.opposite()
        val finishedState = afterTick.stateFor(finishedSide)
        val finishedSpec = afterTick.preset.specFor(finishedSide)

        val bonusMillis = when (afterTick.preset.incrementType) {
            IncrementType.FISCHER -> finishedSpec.incrementMillis
            IncrementType.BRONSTEIN -> {
                val spent = (finishedState.turnStartRemainingMillis - finishedState.remainingMillis)
                    .coerceAtLeast(0L)
                minOf(finishedSpec.incrementMillis, spent)
            }
            IncrementType.SIMPLE_DELAY -> 0L
        }

        val updatedFinished = finishedState.copy(
            remainingMillis = finishedState.remainingMillis + bonusMillis,
            activeDelayMillis = 0L,
            moves = finishedState.moves + 1
        )

        val nextSpec = afterTick.preset.specFor(nextSide)
        val nextDelay = if (afterTick.preset.incrementType == IncrementType.SIMPLE_DELAY) {
            nextSpec.incrementMillis
        } else {
            0L
        }
        val currentNextState = afterTick.stateFor(nextSide)
        val updatedNext = currentNextState.copy(
            activeDelayMillis = nextDelay,
            turnStartRemainingMillis = currentNextState.remainingMillis
        )

        _uiState.update { state ->
            state.copy(
                activePlayer = nextSide,
                whiteState = if (finishedSide == PlayerSide.WHITE) updatedFinished else updatedNext,
                blackState = if (finishedSide == PlayerSide.BLACK) updatedFinished else updatedNext
            )
        }

        feedback.playTap(
            soundEnabled = afterTick.settings.soundEnabled,
            hapticsEnabled = afterTick.settings.hapticsEnabled
        )
        lastTickRealtimeMs = timeMillisProvider()
    }

    internal fun tickAt(nowRealtimeMs: Long) {
        val delta = (nowRealtimeMs - lastTickRealtimeMs).coerceAtLeast(0L)
        lastTickRealtimeMs = nowRealtimeMs
        if (delta == 0L) return

        val state = _uiState.value
        if (state.phase != ClockPhase.RUNNING) return
        val active = state.activePlayer ?: return
        val playerState = state.stateFor(active)

        val prevSeconds = (playerState.remainingMillis + 999L) / 1000L

        var newDelay = playerState.activeDelayMillis
        var newRemaining = playerState.remainingMillis

        if (newDelay > 0L) {
            if (delta <= newDelay) {
                newDelay -= delta
            } else {
                val overflow = delta - newDelay
                newDelay = 0L
                newRemaining = (newRemaining - overflow).coerceAtLeast(0L)
            }
        } else {
            newRemaining = (newRemaining - delta).coerceAtLeast(0L)
        }

        val updatedPlayer = playerState.copy(
            remainingMillis = newRemaining,
            activeDelayMillis = newDelay
        )

        if (newRemaining <= 0L) {
            stopTicker()
            _uiState.update { current ->
                current.copy(
                    phase = ClockPhase.FLAGGED,
                    activePlayer = null,
                    flaggedPlayer = active,
                    whiteState = if (active == PlayerSide.WHITE) updatedPlayer else current.whiteState,
                    blackState = if (active == PlayerSide.BLACK) updatedPlayer else current.blackState
                )
            }
            feedback.playFlagFall(
                soundEnabled = state.settings.soundEnabled,
                hapticsEnabled = state.settings.hapticsEnabled
            )
        } else {
            _uiState.update { current ->
                current.copy(
                    whiteState = if (active == PlayerSide.WHITE) updatedPlayer else current.whiteState,
                    blackState = if (active == PlayerSide.BLACK) updatedPlayer else current.blackState
                )
            }
            val newSeconds = (newRemaining + 999L) / 1000L
            if (newSeconds < prevSeconds && newSeconds in 1L..5L) {
                feedback.playLowTimeTick(soundEnabled = state.settings.soundEnabled)
            }
        }
    }

    private fun applyElapsedToActivePlayer() {
        tickAt(timeMillisProvider())
    }

    private fun startTicker() {
        if (!autoStartLoop) return
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(33L)
                tickAt(timeMillisProvider())
                if (_uiState.value.phase != ClockPhase.RUNNING) break
            }
        }
    }

    private fun stopTicker() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTicker()
        feedback.release()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChessClockViewModel(
                preferencesStore = ClockPreferencesRepository(application),
                feedback = ClockAudioEngine(application)
            ) as T
        }
    }
}
