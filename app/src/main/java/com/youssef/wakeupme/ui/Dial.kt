package com.youssef.wakeupme.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The round face shared by the stopwatch and the countdown: 60 tick marks,
 * an optional progress ring and an optional hand.
 */
@Composable
fun Dial(
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    handFraction: Float? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: @Composable BoxScope.() -> Unit
) {
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val major = i % 5 == 0
                val outer = radius - 4.dp.toPx()
                val inner = outer - if (major) 13.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = tickColor,
                    start = Offset(
                        center.x + (inner * cos(angle)).toFloat(),
                        center.y + (inner * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outer * cos(angle)).toFloat(),
                        center.y + (outer * sin(angle)).toFloat()
                    ),
                    strokeWidth = if (major) 2.4.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            if (progress > 0f) {
                val stroke = 14.dp.toPx()
                val inset = stroke / 2f + 22.dp.toPx()
                val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            if (handFraction != null) {
                val angle = (handFraction * 360.0 - 90.0) * PI / 180.0
                val length = radius - 34.dp.toPx()
                drawLine(
                    color = accent,
                    start = center,
                    end = Offset(
                        center.x + (length * cos(angle)).toFloat(),
                        center.y + (length * sin(angle)).toFloat()
                    ),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = accent, radius = 5.dp.toPx(), center = center)
            }
        }
        content()
    }
}
