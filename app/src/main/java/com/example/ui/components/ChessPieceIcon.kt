package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun ChessKingEmblem(
    color: Color,
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val bodyPath = Path().apply {
            // Base plinth
            moveTo(w * 0.18f, h * 0.88f)
            lineTo(w * 0.82f, h * 0.88f)
            lineTo(w * 0.82f, h * 0.78f)
            lineTo(w * 0.74f, h * 0.72f)
            // Crown curves up
            lineTo(w * 0.84f, h * 0.42f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.34f)
            lineTo(w * 0.36f, h * 0.50f)
            lineTo(w * 0.16f, h * 0.42f)
            lineTo(w * 0.26f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.78f)
            close()
        }

        if (filled) {
            drawPath(path = bodyPath, color = color)
        } else {
            drawPath(
                path = bodyPath,
                color = color,
                style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Cross at crown apex
        val strokeWidth = w * 0.09f
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.10f),
            end = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.32f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(w * 0.39f, h * 0.19f),
            end = androidx.compose.ui.geometry.Offset(w * 0.61f, h * 0.19f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
