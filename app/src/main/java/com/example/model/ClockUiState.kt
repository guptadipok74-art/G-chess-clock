package com.example.model

enum class PlayerSide {
    WHITE,
    BLACK;

    fun opposite(): PlayerSide = if (this == WHITE) BLACK else WHITE
}

enum class ClockPhase {
    READY,
    RUNNING,
    PAUSED,
    FLAGGED
}

data class PlayerClockState(
    val side: PlayerSide,
    val remainingMillis: Long,
    val activeDelayMillis: Long = 0L,
    val moves: Int = 0,
    val turnStartRemainingMillis: Long = remainingMillis
)

data class ClockUiState(
    val preset: TimeControlPreset = DefaultTimePresets.defaultPreset,
    val phase: ClockPhase = ClockPhase.READY,
    val activePlayer: PlayerSide? = null,
    val topSide: PlayerSide = PlayerSide.BLACK,
    val whiteState: PlayerClockState = PlayerClockState(
        side = PlayerSide.WHITE,
        remainingMillis = DefaultTimePresets.defaultPreset.white.baseTimeMillis
    ),
    val blackState: PlayerClockState = PlayerClockState(
        side = PlayerSide.BLACK,
        remainingMillis = DefaultTimePresets.defaultPreset.black.baseTimeMillis
    ),
    val flaggedPlayer: PlayerSide? = null,
    val settings: ClockSettings = ClockSettings(),
    val customPresets: List<TimeControlPreset> = emptyList()
) {
    val bottomSide: PlayerSide
        get() = topSide.opposite()

    fun stateFor(side: PlayerSide): PlayerClockState =
        if (side == PlayerSide.WHITE) whiteState else blackState

    val allPresets: List<TimeControlPreset>
        get() = customPresets + DefaultTimePresets.all

    val hasGameStarted: Boolean
        get() = phase != ClockPhase.READY ||
            whiteState.moves > 0 ||
            blackState.moves > 0 ||
            whiteState.remainingMillis != preset.white.baseTimeMillis ||
            blackState.remainingMillis != preset.black.baseTimeMillis
}
