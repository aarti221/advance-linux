package com.nexos.app.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background

private val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = NexosColors.Primary,
    secondary = NexosColors.Secondary,
    background = NexosColors.Background,
    surface = NexosColors.Surface,
    surfaceVariant = NexosColors.SurfaceVariant,
    onPrimary = NexosColors.PrimaryOn,
    onSecondary = NexosColors.PrimaryOn,
    onBackground = NexosColors.TextOnBackground,
    onSurface = NexosColors.TextOnSurface,
    outline = NexosColors.GlassStroke,
)

/**
 * NEXOS Theme — electric blue, premium, futuristic.
 * Wraps Material 3 with Nexos-specific color tokens and typography.
 */
@Composable
fun NexosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        else -> lightColorScheme(
            primary = NexosColors.Primary,
            secondary = NexosColors.Secondary,
            background = NexosColors.Background,
            surface = NexosColors.Surface,
            onBackground = NexosColors.TextOnBackground,
            onSurface = NexosColors.TextOnSurface,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NexosTypography,
        content = content
    )
}

/**
 * NexosSurface — a translucent glass surface with optional glow border.
 * The core building block of the Nexos visual language.
 */
@Composable
fun NexosSurface(
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    fillAlpha: Float = 0.06f,
    strokeAlpha: Float = 0.18f,
    roundedShapeDp: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        NexosColors.Surface.copy(alpha = fillAlpha),
                        NexosColors.SurfaceVariant.copy(alpha = fillAlpha * 0.8f),
                    ),
                ),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(roundedShapeDp),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            NexosColors.Primary.copy(alpha = strokeAlpha),
                            NexosColors.Secondary.copy(alpha = strokeAlpha * 0.6f),
                        ),
                    ),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(roundedShapeDp),
                ),
            ),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        content()
    }
}
