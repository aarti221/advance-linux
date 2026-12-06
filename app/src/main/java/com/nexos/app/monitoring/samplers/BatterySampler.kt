package com.nexos.app.monitoring.samplers

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * BatterySampler — reads battery level, temperature, and charging state.
 * Uses a sticky intent broadcast (ACTION_BATTERY_CHANGED) which is system-reported.
 */
class BatterySampler private constructor(
    private val context: Context
) {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    /**
     * Sample battery level percent (0–100).
     */
    suspend fun sampleBatteryLevel(): MonitoringMetric<Int> {
        return withContext(Dispatchers.Default) {
            val level = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            } else {
                // Fallback via sticky intent on older APIs
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val rawLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                if (scale > 0) (rawLevel * 100 / scale) else -1
            }

            if (level >= 0) {
                MonitoringMetric.systemReported("battery_level_percent", level, "%")
            } else {
                MonitoringMetric.unavailable("battery_level_percent", "BatteryManager not accessible")
            }
        }
    }

    /**
     * Sample whether the device is charging.
     */
    suspend fun sampleBatteryCharging(): MonitoringMetric<Boolean> {
        return withContext(Dispatchers.Default) {
            val charging = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val status = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            } else {
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }

            MonitoringMetric.systemReported("battery_charging", charging)
        }
    }

    companion object {
        @Volatile private var instance: BatterySampler? = null
        fun get(context: Context): BatterySampler {
            return instance ?: synchronized(this) {
                instance ?: BatterySampler(context.applicationContext).also { instance = it }
            }
        }
    }
}
