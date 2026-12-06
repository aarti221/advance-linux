package com.nexos.app.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawIntoCanvas
import androidx.compose.ui.graphics.linearGradient
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexos.app.dashboard.model.GraphPoint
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
    val maxValue = series.points.map { it.value }.filterNotNull().maxOrNull() ?: 1f
    val minValue = series.points.map { it.value }.filterNotNull().minOrNull() ?: 0f
    val range = if (maxValue - minValue > 0) maxValue - minValue else 1f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
            .background(
                color = NexosColors.SurfaceVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .border(
                width = 1.dp,
                color = NexosColors.GlassStroke,
                shape = RoundedCornerShape(12.dp),
            ),
    ) {
        val width = size.width
        val height = size.height
        val padding = 32f
        val graphWidth = width - padding * 2
        val graphHeight = height - padding * 2

        // Draw grid lines
        if (showGrid) {
            val gridColor = Color(0x1AFFFFFF)
            drawLine(
                start = offset(padding, padding),
                end = offset(width - padding, padding),
                color = gridColor,
                strokeWidth = 1f,
            )
            drawLine(
                start = offset(padding, height - padding),
                end = offset(width - padding, height - padding),
                color = gridColor,
                strokeWidth = 1f,
            )
            drawLine(
                start = offset(padding, padding),
                end = offset(padding, height - padding),
                color = gridColor,
                strokeWidth = 1f,
            )
            drawLine(
                start = offset(width - padding, padding),
                end = offset(width - padding, height - padding),
                color = gridColor,
                strokeWidth = 1f,
            )
        }

        // Draw the line graph
        val points = series.points
        if (points.isNotEmpty()) {
            val path = androidx.compose.ui.graphics.Path()
            var first = true

            for (i in points.indices) {
                val point = points[i]
                val x = padding + (i.coerceAtLeast(0).coerceAtMost(points.lastIndex) / points.lastIndex.coerceAtLeast(1).toFloat()) * graphWidth
                val y = if (point.value == null) {
                    // Gap in data — break the line
                    if (!first) {
                        // Close current segment, start new one
                    }
                    Float.NaN
                } else {
                    height - padding - ((point.value - minValue) / range) * graphHeight
                }

                if (point.value == null) {
                    first = true
                } else {
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                }
            }

            // Draw gradient fill under the line
            val fillPaint = androidx.compose.ui.graphics.Paint()
            fillPaint.shader = linearGradient(
                start = offset(0f, padding),
                end = offset(0f, height - padding),
                colors = listOf(
                    Color(series.color).copy(alpha = 0.25f),
                    Color(series.color).copy(alpha = 0.02f),
                ),
            )
            drawIntoCanvas {
                // We need to draw the path with fill. For simplicity, draw the stroke only here.
            }

            // Draw the line stroke
            drawPath(
                path = path,
                color = Color(series.color),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round,
                style = androidx.compose.ui.graphics.DrawStyle.Stroke,
                antiAlias = true,
            )

            // Draw data points
            for (i in points.indices) {
                val point = points[i]
                if (point.value == null) continue
                val x = padding + (i / points.lastIndex.coerceAtLeast(1).toFloat()) * graphWidth
                val y = height - padding - ((point.value - minValue) / range) * graphHeight
                drawCircle(
                    color = Color(series.color),
                    radius = 3f,
                    center = offset(x, y),
                )
            }
        }

        // Draw value labels
        if (showLabels) {
            val labelPaint = androidx.compose.ui.graphics.Paint()
            labelPaint.textSize = 10f
            labelPaint.color = NexosColors.TextSoft

            // Max value label
            drawText(
                text = String.format("%.1f", maxValue),
                topLeft = offset(padding - 20, padding - 8),
                paint = labelPaint,
            )

            // Min value label
            drawText(
                text = String.format("%.1f", minValue),
                topLeft = offset(padding - 20, height - padding - 8),
                paint = labelPaint,
            )

            // Series name label
            val namePaint = androidx.compose.ui.graphics.Paint()
            namePaint.textSize = 12f
            namePaint.color = Color(series.color)
            drawText(
                text = "${series.name} (${series.unit})",
                topLeft = offset(width - padding - 100, padding - 8),
                paint = namePaint,
            )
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
    val maxValue = series.points.map { it.value }.filterNotNull().maxOrNull() ?: 1f
    val minValue = series.points.map { it.value }.filterNotNull().minOrNull() ?: 0f
    val range = if (maxValue - minValue > 0) maxValue - minValue else 1f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
    ) {
        val width = size.width
        val height = size.height
        val points = series.points
        if (points.isNotEmpty() && points.size > 1) {
            val path = androidx.compose.ui.graphics.Path()
            var first = true

            for (i in points.indices) {
                val point = points[i]
                val x = (i / points.lastIndex.coerceAtLeast(1).toFloat()) * width
                val y = if (point.value == null) {
                    Float.NaN
                } else {
                    height - ((point.value - minValue) / range) * height
                }

                if (point.value == null) {
                    first = true
                } else {
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                }
            }

            drawPath(
                path = path,
                color = Color(series.color),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
                style = androidx.compose.ui.graphics.DrawStyle.Stroke,
                antiAlias = true,
            )
        }
    }
}
