package com.nexos.app.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexos.app.dashboard.model.GraphSeries
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography

/**
 * PerformanceGraph — draws a single metric line graph using Canvas.
 *
 * Honest rendering: gaps in data are shown as breaks in the line.
 * No fake data is generated.
 */
@Composable
fun PerformanceGraph(
    series: GraphSeries,
    modifier: Modifier = Modifier,
    heightDp: Dp = 200.dp,
    showLabels: Boolean = true,
    showGrid: Boolean = true,
) {
    val values = series.points.mapNotNull { it.value }
    val maxValue = values.maxOrNull() ?: 1f
    val minValue = values.minOrNull() ?: 0f
    val range = if (maxValue - minValue > 0f) maxValue - minValue else 1f
    val lineColor = Color(series.color.toInt())

    Column(modifier = modifier.fillMaxWidth()) {
        if (showLabels) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = series.name,
                    style = NexosTypography.LabelSmall,
                    color = NexosColors.TextDim,
                )
                Text(
                    text = "${values.lastOrNull()?.let { String.format("%.1f", it) } ?: "--"} ${series.unit}",
                    style = NexosTypography.LabelSmall,
                    color = lineColor,
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp)
                .background(
                    color = NexosColors.SurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                ),
        ) {
            val width = size.width
            val height = size.height
            val pad = 16f
            val graphWidth = (width - pad * 2).coerceAtLeast(1f)
            val graphHeight = (height - pad * 2).coerceAtLeast(1f)

            // Draw grid lines
            if (showGrid) {
                val gridColor = Color(0x1AFFFFFF)
                val strokePx = 1f
                // horizontal center line
                drawLine(
                    color = gridColor,
                    start = Offset(pad, height / 2f),
                    end = Offset(width - pad, height / 2f),
                    strokeWidth = strokePx,
                )
                // top border line
                drawLine(
                    color = gridColor,
                    start = Offset(pad, pad),
                    end = Offset(width - pad, pad),
                    strokeWidth = strokePx,
                )
                // bottom border line
                drawLine(
                    color = gridColor,
                    start = Offset(pad, height - pad),
                    end = Offset(width - pad, height - pad),
                    strokeWidth = strokePx,
                )
            }

            val points = series.points
            if (points.isEmpty() || points.size < 2) return@Canvas

            // Build path, breaking on null values
            val path = Path()
            var started = false
            val denom = (points.size - 1).coerceAtLeast(1)

            points.forEachIndexed { i, point ->
                val value = point.value
                if (value == null) {
                    started = false
                    return@forEachIndexed
                }
                val x = pad + (i.toFloat() / denom) * graphWidth
                val y = height - pad - ((value - minValue) / range) * graphHeight
                if (!started) {
                    path.moveTo(x, y)
                    started = true
                } else {
                    path.lineTo(x, y)
                }
            }

            // Fill under the line with a subtle gradient
            val fillPath = Path().apply {
                addPath(path)
                lineTo(width - pad, height - pad)
                lineTo(pad, height - pad)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.25f),
                        lineColor.copy(alpha = 0.02f),
                    ),
                    startY = pad,
                    endY = height - pad,
                ),
            )

            // Draw the line itself
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.5f, cap = StrokeCap.Round),
            )

            // Draw data points
            points.forEachIndexed { i, point ->
                val value = point.value ?: return@forEachIndexed
                val x = pad + (i.toFloat() / denom) * graphWidth
                val y = height - pad - ((value - minValue) / range) * graphHeight
                drawCircle(
                    color = lineColor,
                    radius = 3f,
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * MiniGraph — a compact sparkline for the overlay/summary cards.
 */
@Composable
fun MiniGraph(
    series: GraphSeries,
    modifier: Modifier = Modifier,
    heightDp: Dp = 60.dp,
) {
    val values = series.points.mapNotNull { it.value }
    val maxValue = values.maxOrNull() ?: 1f
    val minValue = values.minOrNull() ?: 0f
    val range = if (maxValue - minValue > 0f) maxValue - minValue else 1f
    val lineColor = Color(series.color.toInt())

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp),
    ) {
        val width = size.width
        val height = size.height
        val points = series.points
        if (points.size < 2) return@Canvas

        val path = Path()
        var started = false
        val denom = (points.size - 1).coerceAtLeast(1)

        points.forEachIndexed { i, point ->
            val value = point.value
            if (value == null) {
                started = false
                return@forEachIndexed
            }
            val x = (i.toFloat() / denom) * width
            val y = height - ((value - minValue) / range) * height
            if (!started) {
                path.moveTo(x, y)
                started = true
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2f, cap = StrokeCap.Round),
        )
    }
}