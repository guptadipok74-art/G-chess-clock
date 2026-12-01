package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ChessClockPalette(
    val whitePlateIdle: Color = IvoryPlateIdle,
    val whitePlateActive: Color = IvoryPlateActive,
    val whiteInk: Color = IvoryInk,
    val whiteInkMuted: Color = IvoryInkMuted,
    val blackPlateIdle: Color = CharcoalPlateIdle,
    val blackPlateActive: Color = CharcoalPlateActive,
    val blackInk: Color = CharcoalInk,
    val blackInkMuted: Color = CharcoalInkMuted,
    val activeAccent: Color = EmeraldActive,
    val lowTimeWarning: Color = AmberWarn,
    val lowTimeSurface: Color = AmberSurface,
    val flaggedDanger: Color = CrimsonFlag,
    val flaggedSurface: Color = CrimsonSurface,
    val goldAccent: Color = GoldAccent
)

val LocalChessClockPalette = staticCompositionLocalOf { ChessClockPalette() }

private val TournamentDarkColorScheme = darkColorScheme(
    primary = EmeraldActive,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = CharcoalInk,
    secondary = GoldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = GoldAccent,
    tertiary = AmberWarn,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = CharcoalInk,
    surface = ObsidianSurface,
    onSurface = CharcoalInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = CharcoalInkMuted,
    outline = ObsidianOutline,
    error = CrimsonFlag,
    onError = CharcoalInk,
    errorContainer = CrimsonSurface,
    onErrorContainer = CharcoalInk
)

@Composable
fun ChessClockTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalChessClockPalette provides ChessClockPalette()) {
        MaterialTheme(
            colorScheme = TournamentDarkColorScheme,
            typography = Typography,
            content = content
        )
    }
}
