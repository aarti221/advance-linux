package com.nexos.app.dashboard.model

import com.nexos.app.core.model.PerformanceMode

/**
 * A single performance sample recorded during a gaming session.
 */
data class SessionSample(
    val timestampMillis: Long,
    val cpuUsagePercent: Float?,
    val gpuUsagePercent: Float?,
    val ramUsagePercent: Float?,
    val temperatureCelsius: Float?,
    val fps: Float?,
)

/**
 * Aggregated session statistics.
 */
data class SessionStats(
    val gameName: String,
    val packageName: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null,
    val durationSeconds: Long = 0,
    val avgCpuPercent: Float? = null,
    val avgGpuPercent: Float? = null,
    val avgRamPercent: Float? = null,
    val maxTemperatureCelsius: Float? = null,
    val avgFps: Float? = null,
    val activeProfile: PerformanceMode = PerformanceMode.Standard,
)

/**
 * A point on a performance graph.
 */
data class GraphPoint(
    val timestampMillis: Long,
    val value: Float?,
)

/**
 * A graph series (one metric over time).
 */
data class GraphSeries(
    val name: String,
    val color: Long, // ARGB int
    val points: List<GraphPoint>,
    val unit: String,
)
