package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PlayerSide
import com.example.ui.components.formatClockTime
import com.example.ui.theme.ClockDigitTextStyle

@Composable
fun AdjustTimeDialog(
    side: PlayerSide,
    initialRemainingMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var editedMillis by remember(initialRemainingMillis) {
        mutableLongStateOf(initialRemainingMillis.coerceAtLeast(1_000L))
    }

    val sideName = stringResource(
        if (side == PlayerSide.WHITE) R.string.white_label else R.string.black_label
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${stringResource(R.string.adjust_time)} ($sideName)",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = formatClockTime(editedMillis, showTenthsUnder20s = true),
                    style = ClockDigitTextStyle.copy(
                        fontSize = MaterialTheme.typography.displayLarge.fontSize * 0.72f
                    ),
                    color = MaterialTheme.colorScheme.secondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { editedMillis = (editedMillis - 60_000L).coerceAtLeast(1_000L) },
                        modifier = Modifier.weight(1f).testTag("adjust_minus_1m")
                    ) {
                        Text("-1m")
                    }
                    FilledTonalButton(
                        onClick = { editedMillis = (editedMillis + 60_000L).coerceAtMost(36_000_000L) },
                        modifier = Modifier.weight(1f).testTag("adjust_plus_1m")
                    ) {
                        Text("+1m")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { editedMillis = (editedMillis - 10_000L).coerceAtLeast(1_000L) },
                        modifier = Modifier.weight(1f).testTag("adjust_minus_10s")
                    ) {
                        Text("-10s")
                    }
                    FilledTonalButton(
                        onClick = { editedMillis = (editedMillis + 10_000L).coerceAtMost(36_000_000L) },
                        modifier = Modifier.weight(1f).testTag("adjust_plus_10s")
                    ) {
                        Text("+10s")
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(editedMillis) },
                modifier = Modifier.testTag("adjust_confirm_button")
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("adjust_cancel_button")
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
