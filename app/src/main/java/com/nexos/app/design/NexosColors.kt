package com.nexos.app.design

import androidx.compose.ui.graphics.Color

/**
 * NEXOS Design System — Electric Blue color tokens.
 * Premium, futuristic, technical gaming intelligence.
 */
object NexosColors {

    // Primary brand — electric blue
    val Primary = Color(0xFF00D4FF)
    val PrimaryContainer = Color(0x1A00D4FF)
    val PrimaryOn = Color(0xFF001E2A)

    // Secondary — cyan
    val Secondary = Color(0xFF00B4E8)
    val SecondaryContainer = Color(0x1A00B4E8)

    // Backgrounds — very dark blue-black
    val Background = Color(0xFF050A14)
    val BackgroundVariant = Color(0xFF0A1222)
    val Surface = Color(0xFF0E1628)
    val SurfaceVariant = Color(0xFF141E32)
    val SurfaceBright = Color(0xFF1A263E)

    // Text
    val TextOnBackground = Color(0xFFFFFFFF)
    val TextOnSurface = Color(0xFFFFFFFF)
    val TextDim = Color(0xFFA8B2C8)
    val TextSoft = Color(0xFF6E7A90)

    // Glass / translucent surfaces
    val GlassFill = Color(0x0F000000) // placeholder, composed dynamically
    val GlassFillStrong = Color(0x1A000000)
    val GlassStroke = Color(0x2EFFFFFF)
    val GlassStrokeSoft = Color(0x14FFFFFF)

    // Electric blue accents
    val AccentGlow = Color(0x5900D4FF) // 35% opacity
    val AccentDim = Color(0x1E00D4FF)  // 12% opacity
    val EnergyPulse = Color(0xFF00D4FF)

    // Status colors
    val Success = Color(0xFF00E5A0)
    val Warning = Color(0xFFFFB300)
    val Critical = Color(0xFFFF4444)

    // Thermal states
    val ThermalNormal = Color(0xFF00D4FF)
    val ThermalWarm = Color(0xFFFFB300)
    val ThermalHot = Color(0xFFFF6600)
    val ThermalCritical = Color(0xFFFF4444)

    // Graph / data viz
    val GraphCpu = Color(0xFF00D4FF)
    val GraphGpu = Color(0xFF00B4E8)
    val GraphRam = Color(0xFFA8B2C8)
    val GraphTemp = Color(0xFFFF4444)

    // Utility: create a semi-transparent color
    fun withAlpha(color: Long, alpha: Float): Color =
        Color(
            (color shr 24 and 0xFF toInt()) toInt(),
            (color shr 16 and 0xFF toInt()) toInt(),
            (color shr 8 and 0xFF toInt()) toInt(),
            (color and 0xFF toInt()) toInt(),
        ).copy(alpha = alpha)
}
