package com.nexos.app.monitoring.samplers

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads Android thermal throttling status and battery temperature where available. */
class ThermalSampler private constructor(private val context: Context) {

    suspend fun sampleThermalState(): MonitoringMetric<String> = withContext(Dispatchers.Default) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val state = when (powerManager.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "NORMAL"
                    PowerManager.THERMAL_STATUS_LIGHT -> "WARM"
                    PowerManager.THERMAL_STATUS_MODERATE -> "HOT"
                    PowerManager.THERMAL_STATUS_SEVERE,
                    PowerManager.THERMAL_STATUS_CRITICAL,
                    PowerManager.THERMAL_STATUS_EMERGENCY,
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "CRITICAL"
                    else -> "UNAVAILABLE"
                }
                MonitoringMetric.systemReported("thermal_state", state)
            } catch (_: Exception) {
                MonitoringMetric.unavailable<String>("thermal_state", "Thermal status is not accessible")
            }
        } else {
            MonitoringMetric.unavailable<String>("thermal_state", "Thermal status requires Android 10+")
        }
    }

    /** This is battery temperature, not SoC or device-surface temperature. */
    suspend fun sampleTemperatureCelsius(): MonitoringMetric<Float> = withContext(Dispatchers.IO) {
        try {
            val batteryIntent = context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val tenthsCelsius = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tenthsCelsius >= 0) {
                MonitoringMetric.systemReported(
                    "battery_temperature_celsius",
                    tenthsCelsius / 10.0f,
                    "°C"
                )
            } else {
                MonitoringMetric.unavailable<Float>("battery_temperature_celsius", "Battery temperature is not reported")
            }
        } catch (_: Exception) {
            MonitoringMetric.unavailable<Float>("battery_temperature_celsius", "Battery temperature is not accessible")
        }
    }

    companion object {
        @Volatile private var instance: ThermalSampler? = null
        fun get(context: Context): ThermalSampler =
            instance ?: synchronized(this) {
                instance ?: ThermalSampler(context.applicationContext).also { instance = it }
            }
    }
}
