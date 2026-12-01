package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClockPhase
import com.example.model.IncrementType
import com.example.model.PlayerClockState
import com.example.model.PlayerSide
import com.example.model.TimeControlPreset
import com.example.ui.theme.ClockDigitTextStyle
import com.example.ui.theme.LocalChessClockPalette

@Composable
fun ClockPanel(
    playerState: PlayerClockState,
    preset: TimeControlPreset,
    phase: ClockPhase,
    isActive: Boolean,
    isFlagged: Boolean,
    isWinnerByFlag: Boolean,
    isRotated180: Boolean,
    showMoves: Boolean,
    showTenthsUnder20s: Boolean,
    onTap: () -> Unit,
    onAdjustTimeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChessClockPalette.current
    val isWhite = playerState.side == PlayerSide.WHITE
    val spec = preset.specFor(playerState.side)
    val isLowTime = playerState.remainingMillis in 1L..20_000L
    val isCriticalTime = playerState.remainingMillis in 1L..10_000L

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.985f
            isActive && phase == ClockPhase.RUNNING -> 1.0f
            else -> 0.992f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "panel_scale"
    )

    val targetContainerColor = when {
        isFlagged -> palette.flaggedSurface
        isActive && isWhite -> palette.whitePlateActive
        isActive && !isWhite -> palette.blackPlateActive
        isWhite -> palette.whitePlateIdle
        else -> palette.blackPlateIdle
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(220),
        label = "panel_bg"
    )

    val primaryTextColor = when {
        isFlagged -> palette.blackInk
        isCriticalTime && isActive -> palette.flaggedDanger
        isLowTime && isActive -> palette.lowTimeWarning
        isWhite -> palette.whiteInk
        else -> palette.blackInk
    }

    val mutedTextColor = when {
        isFlagged -> palette.blackInkMuted
        isWhite -> palette.whiteInkMuted
        else -> palette.blackInkMuted
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isFlagged -> palette.flaggedDanger
            isWinnerByFlag -> palette.goldAccent
            isActive && phase == ClockPhase.RUNNING && isCriticalTime -> palette.flaggedDanger
            isActive && phase == ClockPhase.RUNNING && isLowTime -> palette.lowTimeWarning
            isActive && phase == ClockPhase.RUNNING -> palette.activeAccent
            isActive && phase == ClockPhase.PAUSED -> palette.goldAccent
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "panel_border"
    )

    val glowColor = when {
        isFlagged -> palette.flaggedDanger.copy(alpha = 0.24f)
        isActive && phase == ClockPhase.RUNNING && isCriticalTime -> palette.flaggedDanger.copy(alpha = 0.16f)
        isActive && phase == ClockPhase.RUNNING && isLowTime -> palette.lowTimeWarning.copy(alpha = 0.14f)
        isActive && phase == ClockPhase.RUNNING -> palette.activeAccent.copy(alpha = 0.14f)
        else -> Color.Transparent
    }

    val sideLabel = stringResource(if (isWhite) R.string.white_label else R.string.black_label)
    val oppositeLabel = stringResource(if (isWhite) R.string.black_label else R.string.white_label)
    val formattedTime = formatClockTime(playerState.remainingMillis, showTenthsUnder20s)
    val accessibilityDesc = "$sideLabel clock, $formattedTime remaining, ${playerState.moves} moves"

    val canTapPanel = phase == ClockPhase.READY || (phase == ClockPhase.RUNNING && isActive)
    val canAdjustTime = phase == ClockPhase.PAUSED || phase == ClockPhase.READY || phase == ClockPhase.FLAGGED

    Surface(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (isRotated180) 180f else 0f
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                enabled = canTapPanel,
                interactionSource = interactionSource,
                indication = ripple(
                    color = if (isWhite) palette.whiteInk else palette.activeAccent
                ),
                role = Role.Button,
                onClick = onTap
            )
            .semantics {
                contentDescription = accessibilityDesc
            }
            .testTag("clock_panel_${playerState.side.name.lowercase()}"),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) {
            BorderStroke(width = 3.dp, color = borderColor)
        } else {
            BorderStroke(
                width = 1.dp,
                color = if (isWhite) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f)
            )
        },
        tonalElevation = if (isActive) 8.dp else 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (glowColor != Color.Transparent) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.52f),
                                radius = size.maxDimension * 0.72f
                            )
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top Row: Identity, Increment Badge, Moves & Arbiter Edit
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isWhite) {
                            palette.whiteInk.copy(alpha = 0.08f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ChessKingEmblem(
                                color = if (isFlagged) palette.flaggedDanger else primaryTextColor,
                                filled = !isWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = sideLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = primaryTextColor
                            )
                            if (isActive && phase == ClockPhase.RUNNING) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCriticalTime -> palette.flaggedDanger
                                                isLowTime -> palette.lowTimeWarning
                                                else -> palette.activeAccent
                                            }
                                        )
                                )
                            }
                        }
                        if (spec.incrementMillis > 0L) {
                            Text(
                                text = formatIncrementBadge(spec, preset.incrementType),
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showMoves) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isWhite && !isFlagged) {
                                Color.Black.copy(alpha = 0.06f)
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.moves_count, playerState.moves),
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedTextColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = canAdjustTime) {
                        IconButton(
                            onClick = onAdjustTimeClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("adjust_time_${playerState.side.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "${stringResource(R.string.adjust_time)} $sideLabel",
                                tint = mutedTextColor
                            )
                        }
                    }
                }
            }

            // Center: Giant Clock Digits + Simple Delay Bar
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                val digitCount = formattedTime.length
                val baseByWidth = (maxWidth.value / (digitCount * 0.68f)).coerceIn(36f, 112f)
                val baseByHeight = (maxHeight.value * 0.42f).coerceIn(38f, 112f)
                val computedSp = minOf(baseByWidth, baseByHeight).sp

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = formattedTime,
                        style = ClockDigitTextStyle.copy(
                            fontSize = computedSp,
                            lineHeight = computedSp * 1.05f,
                            fontWeight = FontWeight.Bold
                        ),
                        color = primaryTextColor,
                        maxLines = 1,
                        softWrap = false
                    )

                    if (
                        preset.incrementType == IncrementType.SIMPLE_DELAY &&
                        playerState.activeDelayMillis > 0L &&
                        isActive &&
                        phase != ClockPhase.FLAGGED
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val delayFraction = if (spec.incrementMillis > 0L) {
                            (playerState.activeDelayMillis.toFloat() / spec.incrementMillis.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(0.55f)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.delay_badge,
                                    formatDelaySeconds(playerState.activeDelayMillis)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.activeAccent
                            )
                            LinearProgressIndicator(
                                progress = { delayFraction },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = palette.activeAccent,
                                trackColor = mutedTextColor.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }

            // Bottom Footer: Contextual Status
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isFlagged -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.flaggedDanger
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.flagged_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    isWinnerByFlag -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.goldAccent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = palette.whiteInk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.winner_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.whiteInk
                                )
                            }
                        }
                    }
                    isActive && phase == ClockPhase.PAUSED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = palette.goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PAUSED — TAP PLAY TO RESUME",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.goldAccent
                            )
                        }
                    }
                    phase == ClockPhase.READY -> {
                        Text(
                            text = stringResource(R.string.tap_to_start_opponent, oppositeLabel),
                            style = MaterialTheme.typography.labelMedium,
                            color = mutedTextColor
                        )
                    }
                    isActive && phase == ClockPhase.RUNNING -> {
                        Text(
                            text = "TAP TO END TURN",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCriticalTime) palette.flaggedDanger else palette.activeAccent
                        )
                    }
                }
            }
        }
    }
}
