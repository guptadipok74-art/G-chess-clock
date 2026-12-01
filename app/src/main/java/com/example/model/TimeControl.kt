package com.example.model

enum class IncrementType(val label: String, val shortCode: String, val description: String) {
    FISCHER(
        label = "Fischer Increment",
        shortCode = "+",
        description = "Adds bonus time after every move"
    ),
    SIMPLE_DELAY(
        label = "Simple Delay",
        shortCode = "d",
        description = "Waits before your main clock starts counting down"
    ),
    BRONSTEIN(
        label = "Bronstein Delay",
        shortCode = "b",
        description = "Refunds up to the delay amount of time spent on the move"
    )
}

enum class TimeCategory(val label: String) {
    BULLET("Bullet"),
    BLITZ("Blitz"),
    RAPID("Rapid"),
    CLASSICAL("Classical"),
    CUSTOM("Custom")
}

data class PlayerTimeSpec(
    val baseTimeMillis: Long,
    val incrementMillis: Long
)

data class TimeControlPreset(
    val id: String,
    val name: String,
    val category: TimeCategory,
    val incrementType: IncrementType,
    val white: PlayerTimeSpec,
    val black: PlayerTimeSpec = white,
    val isCustom: Boolean = false
) {
    val isAsymmetric: Boolean
        get() = white != black

    fun specFor(side: PlayerSide): PlayerTimeSpec =
        if (side == PlayerSide.WHITE) white else black

    fun formatShortSummary(): String {
        val wMin = white.baseTimeMillis / 60_000L
        val wSec = (white.baseTimeMillis % 60_000L) / 1000L
        val wInc = white.incrementMillis / 1000L
        val baseStr = if (wSec == 0L) "$wMin" else "${wMin}m${wSec}s"
        val incPart = when {
            wInc == 0L -> "+0"
            incrementType == IncrementType.FISCHER -> "+$wInc"
            incrementType == IncrementType.SIMPLE_DELAY -> " d$wInc"
            else -> " b$wInc"
        }
        return if (!isAsymmetric) {
            "$baseStr$incPart"
        } else {
            val bMin = black.baseTimeMillis / 60_000L
            val bInc = black.incrementMillis / 1000L
            "$baseStr$incPart / $bMin+$bInc"
        }
    }
}

data class ClockSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val rotateTopPlayer: Boolean = true,
    val showMoves: Boolean = true,
    val showTenthsUnder20s: Boolean = true,
    val keepScreenOn: Boolean = true
)

object DefaultTimePresets {
    val all: List<TimeControlPreset> = listOf(
        // Bullet
        preset("bullet_1_0", "Bullet 1+0", TimeCategory.BULLET, 1, 0),
        preset("bullet_1_1", "Bullet 1+1", TimeCategory.BULLET, 1, 1),
        preset("bullet_2_1", "Bullet 2+1", TimeCategory.BULLET, 2, 1),
        // Blitz
        preset("blitz_3_0", "Blitz 3+0", TimeCategory.BLITZ, 3, 0),
        preset("blitz_3_2", "Blitz 3+2", TimeCategory.BLITZ, 3, 2),
        preset("blitz_5_0", "Blitz 5+0", TimeCategory.BLITZ, 5, 0),
        preset("blitz_5_3", "Blitz 5+3", TimeCategory.BLITZ, 5, 3),
        // Rapid
        preset("rapid_10_0", "Rapid 10+0", TimeCategory.RAPID, 10, 0),
        preset("rapid_10_5", "Rapid 10+5", TimeCategory.RAPID, 10, 5),
        preset("rapid_15_10", "Rapid 15+10", TimeCategory.RAPID, 15, 10),
        preset("rapid_25_10", "Rapid 25+10", TimeCategory.RAPID, 25, 10),
        // Classical
        preset("classical_30_0", "Classical 30+0", TimeCategory.CLASSICAL, 30, 0),
        preset("classical_30_20", "Classical 30+20", TimeCategory.CLASSICAL, 30, 20),
        preset("classical_60_30", "Classical 60+30", TimeCategory.CLASSICAL, 60, 30),
        preset("classical_90_30", "FIDE 90+30", TimeCategory.CLASSICAL, 90, 30)
    )

    val defaultPreset: TimeControlPreset = all.first { it.id == "rapid_10_0" }

    private fun preset(
        id: String,
        name: String,
        category: TimeCategory,
        minutes: Int,
        incrementSeconds: Int,
        incrementType: IncrementType = IncrementType.FISCHER
    ): TimeControlPreset {
        val spec = PlayerTimeSpec(
            baseTimeMillis = minutes * 60_000L,
            incrementMillis = incrementSeconds * 1_000L
        )
        return TimeControlPreset(
            id = id,
            name = name,
            category = category,
            incrementType = incrementType,
            white = spec,
            black = spec,
            isCustom = false
        )
    }
}
