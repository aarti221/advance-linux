package com.nexos.app.monitoring.samplers

import android.content.Context
import android.os.Build
import android.view.Choreographer
import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * FpsSampler — measures frame rate.
 *
 * CRITICAL HONESTY NOTE: Android does NOT provide a universal public API that reports
 * the exact FPS of every third-party game on every device. This sampler implements
 * only supported methods and classifies each result:
 *
 * 1. Game Frame Metrics API: system API (@SystemApi), not available to ordinary apps.
 *    Game FPS is therefore reported as UNAVAILABLE — never fabricated.
 *
 * 2. Choreographer frame callbacks: Measures THIS app's (Nexos's) own frame rate,
 *    not the game's. Labeled clearly as "Nexos UI FPS" — never confused with game FPS.
 *
 * 3. SurfaceFlinger latency via dumpsys: requires privileged access; unavailable here.
 */
class FpsSampler private constructor(
    private val context: Context
) {

    /**
     * Sample game FPS.
     *
     * The Game Frame Metrics API (GameManager.getFrameMetrics) is a system API that
     * ordinary apps cannot call, and most third-party games do not report frame
     * metrics anyway. We report UNAVAILABLE with an honest reason rather than
     * presenting a guessed number as measured data.
     */
    suspend fun sampleGameFps(): MonitoringMetric<Float> {
        return MonitoringMetric.unavailable(
            "game_fps",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                "Game frame metrics require system API access; not available to third-party apps"
            } else {
                "Game frame metrics require API 24+"
            },
            "fps"
        )
    }

    /**
     * Sample Nexos's own UI frame rate via Choreographer.
     * This measures Nexos's rendering, NOT the game's. Labeled clearly.
     */
    suspend fun sampleNexosUiFps(): MonitoringMetric<Float> {
        return withContext(Dispatchers.Main) {
            val fps = measureChoreographerFps()
            if (fps != null) {
                MonitoringMetric.measured("nexos_ui_fps", fps, "fps")
            } else {
                MonitoringMetric.unavailable(
                    "nexos_ui_fps",
                    "Choreographer frame callback not available",
                    "fps"
                )
            }
        }
    }

    /**
     * Count real Choreographer frame callbacks over a one-second window and derive FPS.
     * Returns null if no frames were delivered (e.g. window not visible).
     */
    private suspend fun measureChoreographerFps(): Float? =
        suspendCancellableCoroutine { continuation ->
            val choreographer = Choreographer.getInstance()
            val startNanos = System.nanoTime()
            var frameCount = 0

            val callback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    frameCount++
                    val elapsedNanos = frameTimeNanos - startNanos
                    if (elapsedNanos < WINDOW_NANOS) {
                        choreographer.postFrameCallback(this)
                    } else {
                        val seconds = elapsedNanos / 1_000_000_000f
                        if (continuation.isActive) {
                            continuation.resume(
                                if (seconds > 0f) frameCount / seconds else null
                            )
                        }
                    }
                }
            }

            choreographer.postFrameCallback(callback)
            continuation.invokeOnCancellation {
                choreographer.removeFrameCallback(callback)
            }
        }

    companion object {
        private const val WINDOW_NANOS = 1_000_000_000L

        @Volatile private var instance: FpsSampler? = null
        fun get(context: Context): FpsSampler {
            return instance ?: synchronized(this) {
                instance ?: FpsSampler(context.applicationContext).also { instance = it }
            }
        }
    }
}
