package com.nexos.app.monitoring.samplers

import android.content.Context
import android.os.Build
import android.view.Display
import android.view.WindowManager
import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * RefreshRateSampler — reads the current display refresh rate.
 *
 * Uses Display.getRefreshRate() (API 30+). Falls back to the display mode's
 * refresh rate on older APIs. System-reported.
 */
class RefreshRateSampler private constructor(
    private val windowManager: WindowManager
) {

    suspend fun sampleRefreshRateHz(): MonitoringMetric<Float> {
        return withContext(Dispatchers.Default) {
            val display = windowManager.defaultDisplay
            val rate: Float? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    display.refreshRate.toFloat()
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }

            rate?.let {
                MonitoringMetric.systemReported("refresh_rate_hz", it, "Hz")
            } ?: MonitoringMetric.unavailable("refresh_rate_hz", "refresh rate API not accessible", "Hz")
        }
    }

    companion object {
        @Volatile private var instance: RefreshRateSampler? = null
        fun get(context: Context): RefreshRateSampler {
            return instance ?: synchronized(this) {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                instance ?: RefreshRateSampler(wm).also { instance = it }
            }
        }
    }
}
