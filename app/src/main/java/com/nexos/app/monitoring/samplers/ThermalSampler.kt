package com.nexos.app.monitoring.samplers

import android.content.Context
import android.os.Build
import android.os.BatteryManager
import android.os.ThermalManager
import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ThermalSampler — reads thermal state and temperature.
 *
 * Uses ThermalManager (API 31+) for thermal state, and BatteryManager
 * for battery temperature (reported in tenths of a degree Celsius).
 * Both are system-reported values.
 *
 * Device skin temperature is not available via public API on most devices.
 */
class ThermalSampler private constructor(
    private val context: Context
) {

    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    /**
     * Sample thermal state as a string (NORMAL / WARM / HOT / CRITICAL / UNAVAILABLE).
     */
    suspend fun sampleThermalState(): MonitoringMetric<String> {
        return withContext(Dispatchers.Default) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    val thermalManager = context.getSystemService(Context.THERMAL_SERVICE) as ThermalManager
                    val status = thermalManager.currentTemperatureStatus
                    val state = when (status) {
                        ThermalManager.THERMAL_STATUS_NORMAL -> "NORMAL"
                        ThermalManager.THERMAL_STATUS_WARM -> "WARM"
                        ThermalManager.THERMAL_STATUS_HOT -> "HOT"
                        ThermalManager.THERMAL_STATUS_CRITICAL -> "CRITICAL"
                        else -> "UNAVAILABLE"
                    }
                    MonitoringMetric.systemReported("thermal_state", state)
                } catch (_: Exception) {
                    MonitoringMetric.unavailable("thermal_state", "ThermalManager not accessible")
                }
            } else {
                MonitoringMetric.unavailable("thermal_state", "ThermalManager requires API 31+")
            }
        }
    }

    /**
     * Sample device/battery temperature in Celsius.
     * System-reported via BatteryManager (tenths of a degree).
     * This is battery temperature, not necessarily skin/SoC temperature.
     */
    suspend fun sampleTemperatureCelsius(): MonitoringMetric<Float> {
        return withContext(Dispatchers.Default) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                try {
                    val tempInt = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_TEMPERATURE)
                    val tempCelsius = tempInt / 10.0f
                    MonitoringMetric.systemReported("device_temperature_celsius", tempCelsius, "°C")
                } catch (_: Exception) {
                    MonitoringMetric.unavailable("device_temperature_celsius", "BatteryManager temperature not accessible")
                }
            } else {
                MonitoringMetric.unavailable("device_temperature_celsius", "BatteryManager requires API 21+")
            }
        }
    }

    companion object {
        @Volatile private var instance: ThermalSampler? = null
        fun get(context: Context): ThermalSampler {
            return instance ?: synchronized(this) {
                instance ?: ThermalSampler(context.applicationContext).also { instance = it }
            }
        }
    }
}
