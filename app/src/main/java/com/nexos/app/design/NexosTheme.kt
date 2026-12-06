package com.nexos.app.design

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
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
 * Material 3 Typography assembled from the Nexos text tokens.
 * The tokens keep their explicit colors; MaterialTheme supplies the shapes.
 */
private val NexosMaterialTypography = Typography(
    displayLarge = NexosTypography.DisplayLarge,
    displayMedium = NexosTypography.DisplayMedium,
    headlineLarge = NexosTypography.HeadlineLarge,
    headlineMedium = NexosTypography.HeadlineMedium,
    headlineSmall = NexosTypography.HeadlineSmall,
    bodyLarge = NexosTypography.BodyLarge,
    bodyMedium = NexosTypography.BodyMedium,
    bodySmall = NexosTypography.BodySmall,
    labelLarge = NexosTypography.LabelLarge,
    labelMedium = NexosTypography.LabelMedium,
    labelSmall = NexosTypography.LabelSmall,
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
        typography = NexosMaterialTypography,
        content = content
    )
}

/**
 * NexosSurface — a translucent glass surface with optional glow border.
 * The core building block of the Nexos visual language.
 */
@Composable
fun NexosSurface(
    modifier: Modifier = Modifier,
    fillAlpha: Float = 0.06f,
    strokeAlpha: Float = 0.18f,
    roundedShapeDp: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(roundedShapeDp)
    Box(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NexosColors.Surface.copy(alpha = fillAlpha),
                        NexosColors.SurfaceVariant.copy(alpha = fillAlpha * 0.8f),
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
