package com.example.ui.components

import com.example.model.IncrementType
import com.example.model.PlayerTimeSpec
import java.util.Locale

fun formatClockTime(millis: Long, showTenthsUnder20s: Boolean): String {
    val safeMillis = millis.coerceAtLeast(0L)
    if (safeMillis < 20_000L && showTenthsUnder20s) {
        val totalSeconds = safeMillis / 1000L
        val tenths = (safeMillis % 1000L) / 100L
        return String.format(Locale.US, "%d.%d", totalSeconds, tenths)
    }
    val ceilSeconds = if (safeMillis == 0L) 0L else (safeMillis + 999L) / 1000L
    val hours = ceilSeconds / 3600L
    val minutes = (ceilSeconds % 3600L) / 60L
    val seconds = ceilSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatDelaySeconds(millis: Long): String {
    val safe = millis.coerceAtLeast(0L)
    val secs = safe / 1000L
    val tenths = (safe % 1000L) / 100L
    return String.format(Locale.US, "%d.%ds", secs, tenths)
}

fun formatIncrementBadge(spec: PlayerTimeSpec, incrementType: IncrementType): String {
    val sec = spec.incrementMillis / 1000L
    if (sec <= 0L) return "Sudden Death"
    return when (incrementType) {
        IncrementType.FISCHER -> "+${sec}s Fischer"
        IncrementType.SIMPLE_DELAY -> "${sec}s Delay"
        IncrementType.BRONSTEIN -> "${sec}s Bronstein"
    }
}
