package com.nexos.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexos.app.design.NexosColors

/**
 * GlassSurface — a frosted glass panel with a thin luminous electric-blue edge.
 * Used throughout Nexos for cards, panels, and dialogs.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    fillAlpha: Float = 0.06f,
    strokeAlpha: Float = 0.18f,
    cornerDp: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerDp)
    Box(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(
                            red = 0.055f,
                            green = 0.063f,
                            blue = 0.082f,
                            alpha = fillAlpha,
                        ),
                        Color(
                            red = 0.078f,
                            green = 0.094f,
                            blue = 0.149f,
                            alpha = fillAlpha * 0.85f,
                        ),
                    ),
                ),
                shape = shape,
            )
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            NexosColors.Primary.copy(alpha = strokeAlpha),
                            NexosColors.Secondary.copy(alpha = strokeAlpha * 0.6f),
                        ),
                    ),
                ),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * GlassCard — convenience variant with default elevation shadow for content cards.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerDp: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        fillAlpha = 0.08f,
        strokeAlpha = 0.16f,
        cornerDp = cornerDp,
        content = content,
    )
}