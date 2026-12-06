package com.nexos.app.design

import androidx.compose.foundation.isSystemInLargeFont
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalFontFamily

/**
 * NEXOS Typography — clean, technical, premium.
 * Uses the system sans font with precise weights and spacing.
 */
object NexosTypography {

    val FontFamilyDefault = FontFamily.Default

    // Display — large headings, branding
    val DisplayLarge = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = -0.5.sp,
        color = NexosColors.TextOnBackground,
    )

    val DisplayMedium = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = -0.25.sp,
        color = NexosColors.TextOnBackground,
    )

    // Headings — screen titles
    val HeadlineLarge = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = 0.sp,
        color = NexosColors.TextOnSurface,
    )

    val HeadlineMedium = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = 0.15.sp,
        color = NexosColors.TextOnSurface,
    )

    val HeadlineSmall = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = 0.15.sp,
        color = NexosColors.TextOnSurface,
    )

    // Body — primary reading text
    val BodyLarge = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.25.sp,
        color = NexosColors.TextOnBackground,
        lineHeight = 24.sp,
    )

    val BodyMedium = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.25.sp,
        color = NexosColors.TextOnBackground,
        lineHeight = 20.sp,
    )

    val BodySmall = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
        color = NexosColors.TextDim,
        lineHeight = 18.sp,
    )

    // Label — buttons, chips, small UI text
    val LabelLarge = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        letterSpacing = 0.1.sp,
        color = NexosColors.TextOnSurface,
    )

    val LabelMedium = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp,
        color = NexosColors.TextOnSurface,
    )

    val LabelSmall = TextStyle(
        fontFamily = FontFamilyDefault,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
        color = NexosColors.TextSoft,
    )

    // Monospace — technical readouts, metrics
    val MonoMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.25.sp,
        color = NexosColors.TextOnSurface,
    )

    val MonoLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        letterSpacing = 0.sp,
        color = NexosColors.TextOnBackground,
    )
}
