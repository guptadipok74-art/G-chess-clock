package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ClockDigitTextStyle
import java.util.Locale

@Composable
fun SetTimeDialog(
    initialMillis: Long,
    onConfirm: (hours: Int, minutes: Int, seconds: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val totalInitSeconds = (initialMillis / 1_000L).coerceAtLeast(1L)
    val initH = (totalInitSeconds / 3600L).toInt().coerceIn(0, 23)
    val initM = ((totalInitSeconds % 3600L) / 60L).toInt().coerceIn(0, 59)
    val initS = (totalInitSeconds % 60L).toInt().coerceIn(0, 59)

    var hoursText by remember(initialMillis) { mutableStateOf(initH.toString()) }
    var minutesText by remember(initialMillis) { mutableStateOf(initM.toString()) }
    var secondsText by remember(initialMillis) { mutableStateOf(initS.toString()) }

    val hours = (hoursText.toIntOrNull() ?: 0).coerceIn(0, 23)
    val minutes = (minutesText.toIntOrNull() ?: 0).coerceIn(0, 59)
    val seconds = (secondsText.toIntOrNull() ?: 0).coerceIn(0, 59)
    val totalSeconds = (hours * 3600) + (minutes * 60) + seconds
    val isValid = totalSeconds > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.set_time),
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
                    text = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds),
                    style = ClockDigitTextStyle.copy(
                        fontSize = MaterialTheme.typography.headlineMedium.fontSize * 1.25f
                    ),
                    color = if (isValid) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeUnitFieldColumn(
                        label = "Hours",
                        valueText = hoursText,
                        maxVal = 23,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(2)
                            val clamped = filtered.toIntOrNull()?.coerceIn(0, 23)?.toString() ?: ""
                            hoursText = if (filtered.isEmpty()) "" else clamped
                        },
                        onStep = { delta ->
                            val next = (hours + delta).coerceIn(0, 23)
                            hoursText = next.toString()
                        },
                        unitTag = "hours",
                        modifier = Modifier.weight(1f)
                    )

                    TimeUnitFieldColumn(
                        label = "Minutes",
                        valueText = minutesText,
                        maxVal = 59,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(2)
                            val clamped = filtered.toIntOrNull()?.coerceIn(0, 59)?.toString() ?: ""
                            minutesText = if (filtered.isEmpty()) "" else clamped
                        },
                        onStep = { delta ->
                            val next = (minutes + delta).coerceIn(0, 59)
                            minutesText = next.toString()
                        },
                        unitTag = "minutes",
                        modifier = Modifier.weight(1f)
                    )

                    TimeUnitFieldColumn(
                        label = "Seconds",
                        valueText = secondsText,
                        maxVal = 59,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }.take(2)
                            val clamped = filtered.toIntOrNull()?.coerceIn(0, 59)?.toString() ?: ""
                            secondsText = if (filtered.isEmpty()) "" else clamped
                        },
                        onStep = { delta ->
                            val next = (seconds + delta).coerceIn(0, 59)
                            secondsText = next.toString()
                        },
                        unitTag = "seconds",
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!isValid) {
                    Text(
                        text = "Enter at least 1 second",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hours, minutes, seconds) },
                enabled = isValid,
                modifier = Modifier.testTag("set_time_confirm_button")
            ) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("set_time_cancel_button")
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun TimeUnitFieldColumn(
    label: String,
    valueText: String,
    maxVal: Int,
    onValueChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    unitTag: String,
    modifier: Modifier = Modifier
) {
    val currentVal = (valueText.toIntOrNull() ?: 0).coerceIn(0, maxVal)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            onClick = { onStep(1) },
            enabled = currentVal < maxVal,
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("set_time_${unitTag}_plus")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Increase $label",
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        OutlinedTextField(
            value = valueText,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = ClockDigitTextStyle.copy(
                fontSize = MaterialTheme.typography.titleLarge.fontSize,
                textAlign = TextAlign.Center
            ),
            placeholder = {
                Text(
                    text = "0",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("set_time_${unitTag}_input")
        )

        Surface(
            onClick = { onStep(-1) },
            enabled = currentVal > 0,
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("set_time_${unitTag}_minus")
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Decrease $label",
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}
