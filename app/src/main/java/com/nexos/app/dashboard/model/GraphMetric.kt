package com.nexos.app.dashboard.model

/**
 * Metrics that can be plotted on the landscape dashboard graphs.
 * The colour is an ARGB value used directly by the Canvas renderer.
 */
enum class GraphMetric(
    val displayName: String,
    val color: Long,
    val unit: String,
) {
    CPU("CPU", 0xFF00D4FF, "%"),
    GPU("GPU", 0xFF00B4E8, "%"),
    RAM("RAM", 0xFFA8B2C8, "%"),
    TEMP("Temp", 0xFFFF4444, "°C"),
    FPS("FPS", 0xFF00E5A0, "fps"),
}
