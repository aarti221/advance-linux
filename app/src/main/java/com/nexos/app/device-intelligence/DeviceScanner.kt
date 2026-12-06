package com.nexos.app.deviceintelligence

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.BatteryManager
import android.os.PowerManager
import android.content.Intent
import android.content.IntentFilter
import android.util.DisplayMetrics
import android.view.WindowManager
import com.nexos.app.deviceintelligence.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.FileReader

/**
 * The ten stages of the initial device intelligence scan.
 * Each stage runs independently and reports its own findings as they become available.
 * No stage artificially delays the scan; if a stage finishes early, results are reported immediately.
 */
enum class ScanStage(
    val id: Int,
    val title: String,
    val description: String
) {
    SYSTEM_ID(1, "System Identification", "Identifying device manufacturer, model, and Android version"),
    CPU_ANALYSIS(2, "CPU Analysis", "Detecting CPU cores, architecture, and frequency"),
    GPU_ANALYSIS(3, "GPU & Graphics Analysis", "Detecting GPU model, vendor, and graphics capabilities"),
    RAM_ANALYSIS(4, "RAM Analysis", "Measuring total and available memory"),
    STORAGE_ANALYSIS(5, "Storage Analysis", "Checking internal storage capacity and free space"),
    ANDROID_KERNEL(6, "Android & Kernel Information", "Reading API level and kernel version"),
    THERMAL_CAPABILITY(7, "Thermal Capability", "Checking thermal state and temperature sensors"),
    DISPLAY_REFRESH(8, "Display & Refresh Rate", "Reading screen resolution, density, and refresh rate"),
    BACKGROUND_ENV(9, "Background Process Environment", "Evaluating background process limits and low-RAM status"),
    OPTIMIZATION_CAPABILITIES(10, "Optimization Capabilities", "Checking Game Mode, performance hints, and refresh override");

    companion object {
        fun byId(id: Int): ScanStage = values().firstOrNull { it.id == id } ?: SYSTEM_ID
    }
}

/**
 * Result of a single scan stage.
 */
data class StageResult(
    val stage: ScanStage,
    val findings: Map<String, String> = emptyMap(),
    val error: String? = null
)

/**
 * Listener for scan progress updates.
 */
interface ScanListener {
    fun onStageResult(result: StageResult)
    fun onScanComplete(profile: DeviceProfile)
}

/**
 * DeviceScanner — performs the 10-stage initial device intelligence scan asynchronously.
 *
 * All metrics report their provenance (MEASURED / SYSTEM_REPORTED / ESTIMATED / UNAVAILABLE).
 * If a metric cannot be accessed, it is reported as unavailable — never invented.
 */
class DeviceScanner internal constructor(
    private val context: Context,
    private val listener: ScanListener? = null
) {

    private val packageManager = context.packageManager
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    /**
     * Run the full 10-stage scan.
     * Target duration: 1–2 minutes depending on device and available APIs.
     * Does not artificially delay if stages finish early.
     */
    suspend fun scanFullDevice(): DeviceProfile {
        val start = System.currentTimeMillis()

        // Stage 1: System identification
        val sysId = runStage(ScanStage.SYSTEM_ID) { systemIdentification() }

        // Stage 2: CPU analysis
        val cpu = runStage(ScanStage.CPU_ANALYSIS) { cpuAnalysis() }

        // Stage 3: GPU analysis
        val gpu = runStage(ScanStage.GPU_ANALYSIS) { gpuAnalysis() }

        // Stage 4: RAM analysis
        val ram = runStage(ScanStage.RAM_ANALYSIS) { ramAnalysis() }

        // Stage 5: Storage analysis
        val storage = runStage(ScanStage.STORAGE_ANALYSIS) { storageAnalysis() }

        // Stage 6: Android & kernel
        val androidKernel = runStage(ScanStage.ANDROID_KERNEL) { androidAndKernel() }

        // Stage 7: Thermal capability
        val thermal = runStage(ScanStage.THERMAL_CAPABILITY) { thermalCapability() }

        // Stage 8: Display & refresh
        val display = runStage(ScanStage.DISPLAY_REFRESH) { displayAndRefresh() }

        // Stage 9: Background environment
        val background = runStage(ScanStage.BACKGROUND_ENV) { backgroundEnvironment() }

        // Stage 10: Optimization capabilities
        val optimization = runStage(ScanStage.OPTIMIZATION_CAPABILITIES) { optimizationCapabilities() }

        val profile = DeviceProfile(
            manufacturer = sysId["manufacturer"]?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not detected"),
            model = sysId["model"]?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not detected"),
            androidVersion = androidKernel["androidVersion"]?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not detected"),
            apiLevel = androidKernel["apiLevel"]?.toIntOrNull()?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not detected"),
            kernelVersion = androidKernel["kernelVersion"]?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not detected"),
            cpuCores = cpu["cores"]?.toIntOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            cpuArchitecture = cpu["architecture"]?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            cpuMaxFrequencyMHz = cpu["maxFreqMHz"]?.toLongOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            cpuUsagePercent = TelemetryMetric.unavailable("monitoring not started"),
            gpuModel = gpu["model"]?.takeIf { it.isNotEmpty() }?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("GPU renderer API requires EGL surface"),
            gpuVendor = gpu["vendor"]?.takeIf { it.isNotEmpty() }?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("GPU renderer API requires EGL surface"),
            gpuUsagePercent = TelemetryMetric.unavailable("monitoring not started"),
            gpuMaxFrequencyMHz = gpu["maxFreqMHz"]?.toLongOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            ramTotalBytes = ram["totalBytes"]?.toLongOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            ramAvailableBytes = ram["availableBytes"]?.toLongOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            ramUsagePercent = TelemetryMetric.unavailable("monitoring not started"),
            storageTotalBytes = storage["totalBytes"]?.toLongOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            storageFreeBytes = storage["freeBytes"]?.toLongOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            batteryLevelPercent = TelemetryMetric.unavailable("not scanned in this stage"),
            batteryTemperatureCelsius = thermal["tempCelsius"]?.toFloatOrNull()?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not accessible"),
            batteryCharging = TelemetryMetric.unavailable("not scanned in this stage"),
            thermalState = thermal["state"]?.let {
                TelemetryMetric.measured(when (it) {
                    "NORMAL" -> ThermalState.NORMAL
                    "WARM" -> ThermalState.WARM
                    "HOT" -> ThermalState.HOT
                    "CRITICAL" -> ThermalState.CRITICAL
                    else -> ThermalState.UNAVAILABLE
                })
            } ?: TelemetryMetric.unavailable("thermal API not accessible"),
            deviceTemperatureCelsius = thermal["tempCelsius"]?.toFloatOrNull()?.let { TelemetryMetric.systemReported(it) } ?: TelemetryMetric.unavailable("not accessible"),
            refreshRateHz = display["refreshRateHz"]?.toFloatOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            screenWidthPx = display["widthPx"]?.toIntOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            screenHeightPx = display["heightPx"]?.toIntOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            screenDensity = display["density"]?.toFloatOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            backgroundProcessLimit = background["limit"]?.toIntOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not exposed by public API"),
            isLowRamDevice = background["lowRam"]?.toBooleanStrictOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not accessible"),
            shizukuAvailable = TelemetryMetric.unavailable("Shizuku not checked"),
            shizukuConnected = TelemetryMetric.unavailable("Shizuku not checked"),
            shizukuIdentity = TelemetryMetric.unavailable("Shizuku not checked"),
            gameModeSupported = optimization["gameMode"]?.toBooleanStrictOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not detected"),
            performanceHintSupported = optimization["perfHint"]?.toBooleanStrictOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not detected"),
            refreshRateOverrideSupported = optimization["refreshOverride"]?.toBooleanStrictOrNull()?.let { TelemetryMetric.measured(it) } ?: TelemetryMetric.unavailable("not detected"),
            scannedAtMillis = start,
        )

        listener?.onScanComplete(profile)
        return profile
    }

    /**
     * Execute a single scan stage and return findings.
     */
    private suspend fun <T> runStage(stage: ScanStage, block: suspend () -> Map<String, String>): Map<String, String> {
        return withContext(Dispatchers.Default) {
            val findings = try {
                block()
            } catch (e: Exception) {
                mapOf("error" to (e.message ?: "unknown error"))
            }
            val result = StageResult(
                stage = stage,
                findings = findings - "error",
                error = findings["error"]
            )
            listener?.onStageResult(result)
            findings
        }
    }

    // ── Individual stage implementations ──
    // All read from real Android APIs or sysfs where accessible. No fabricated values.

    @Suppress("DEPRECATION")
    private suspend fun systemIdentification(): Map<String, String> = withContext(Dispatchers.Default) {
        mapOf(
            "manufacturer" to Build.MANUFACTURER,
            "model" to Build.MODEL,
        )
    }

    private suspend fun cpuAnalysis(): Map<String, String> = withContext(Dispatchers.Default) {
        val cores = Runtime.getRuntime().availableProcessors()
        val architecture = System.getProperty("os.arch") ?: Build.CPU_ABI

        // Try reading max frequency from sysfs (may be unavailable on some OEMs / SELinux)
        var maxFreqMHz: String? = null
        try {
            val cpu0 = java.io.File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
            if (cpu0.exists()) {
                BufferedReader(FileReader(cpu0)).use { reader ->
                    maxFreqMHz = reader.readLine()?.trim()
                }
            }
        } catch (_: Exception) {
            // sysfs not accessible; report unavailable
        }

        mapOf(
            "cores" to cores.toString(),
            "architecture" to architecture,
            "maxFreqMHz" to (maxFreqMHz ?: ""),
        )
    }

    private suspend fun gpuAnalysis(): Map<String, String> = withContext(Dispatchers.Default) {
        // GPU renderer/model requires an EGL surface via GLSurfaceView, which is not
        // appropriate during an initial scan. Report as unavailable until the monitoring
        // subsystem (Milestone 5) can query it with a proper surface.
        mapOf(
            "model" to "",
            "vendor" to "",
            "maxFreqMHz" to "",
        )
    }

    private suspend fun ramAnalysis(): Map<String, String> = withContext(Dispatchers.Default) {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        mapOf(
            "totalBytes" to memInfo.totalMem.toString(),
            "availableBytes" to memInfo.availMem.toString(),
        )
    }

    private suspend fun storageAnalysis(): Map<String, String> = withContext(Dispatchers.Default) {
        val stats = android.os.StatFs(context.filesDir.path)
        val blockSize = stats.blockSizeLong
        val total = stats.blockCountLong * blockSize
        val free = stats.availableBlocksLong * blockSize
        mapOf(
            "totalBytes" to total.toString(),
            "freeBytes" to free.toString(),
        )
    }

    @Suppress("DEPRECATION")
    private suspend fun androidAndKernel(): Map<String, String> = withContext(Dispatchers.Default) {
        val apiLevel = Build.VERSION.SDK_INT.toString()
        val androidVersion = Build.VERSION.RELEASE
        val kernel = readKernelVersion()
        mapOf(
            "androidVersion" to androidVersion,
            "apiLevel" to apiLevel,
            "kernelVersion" to kernel,
        )
    }

    private suspend fun thermalCapability(): Map<String, String> = withContext(Dispatchers.Default) {
        var state = "UNAVAILABLE"
        var temp: String? = null

        // Android ThermalManager (API 31+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                state = when (powerManager.currentThermalStatus) {
                    PowerManager.THERMAL_STATUS_NONE -> "NORMAL"
                    PowerManager.THERMAL_STATUS_LIGHT -> "WARM"
                    PowerManager.THERMAL_STATUS_MODERATE -> "HOT"
                    PowerManager.THERMAL_STATUS_SEVERE,
                    PowerManager.THERMAL_STATUS_CRITICAL,
                    PowerManager.THERMAL_STATUS_EMERGENCY,
                    PowerManager.THERMAL_STATUS_SHUTDOWN -> "CRITICAL"
                    else -> "UNAVAILABLE"
                }
            } catch (_: Exception) {
                // thermal service not accessible
            }
        }

        // Battery temperature via BatteryManager (system-reported, tenths of Celsius)
        try {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tempTenthsCelsius = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tempTenthsCelsius >= 0) {
                temp = (tempTenthsCelsius / 10.0f).toString()
            }
        } catch (_: Exception) {
            // ignore
        }

        mapOf(
            "state" to state,
            "tempCelsius" to (temp ?: ""),
        )
    }

    private suspend fun displayAndRefresh(): Map<String, String> = withContext(Dispatchers.Default) {
        val metrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(metrics)

        var refreshRate: String? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                refreshRate = windowManager.defaultDisplay.refreshRate.toString()
            } catch (_: Exception) {
                // fallback below
            }
        }
        if (refreshRate == null) {
            try {
                refreshRate = windowManager.defaultDisplay.refreshRate.toString()
            } catch (_: Exception) {
                // ignore
            }
        }

        mapOf(
            "widthPx" to metrics.widthPixels.toString(),
            "heightPx" to metrics.heightPixels.toString(),
            "density" to metrics.density.toString(),
            "refreshRateHz" to (refreshRate ?: ""),
        )
    }

    private suspend fun backgroundEnvironment(): Map<String, String> = withContext(Dispatchers.Default) {
        // ActivityManager.maxBackgroundProcesses is a hidden API; the public surface
        // exposes isLowRamDevice. Report the limit as empty (=> unavailable) instead
        // of inventing a number.
        val lowRam = activityManager.isLowRamDevice
        mapOf(
            "limit" to "",
            "lowRam" to lowRam.toString(),
        )
    }

    private suspend fun optimizationCapabilities(): Map<String, String> = withContext(Dispatchers.Default) {
        var gameMode: String? = null
        var perfHint: String? = null
        var refreshOverride = false

        // Game Mode API (API 31+). GameManager.getGameMode() is the public entry point;
        // the class/package name differs between releases, so resolve it reflectively.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val gameManager = context.getSystemService(Context.GAME_SERVICE)
                if (gameManager != null) {
                    val mode = gameManager.javaClass
                        .getMethod("getGameMode")
                        .invoke(gameManager) as? Int
                    gameMode = ((mode ?: 0) != 0).toString()
                }
            } catch (_: Exception) {
                // Game Mode not available on this build
            }
        }

        // Performance Hint API (API 34+). isSupported(int,int) is a system API;
        // resolve reflectively and stay honest when it is not present.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                val hintManager = context.getSystemService(Context.PERFORMANCE_HINT_SERVICE)
                if (hintManager != null) {
                    val supported = hintManager.javaClass
                        .getMethod("isSupported", Integer.TYPE, Integer.TYPE)
                        .invoke(hintManager, android.os.Process.myPid(), 0) as? Boolean
                    perfHint = supported?.toString()
                }
            } catch (_: Exception) {
                // not supported / not accessible
            }
        }

        // Refresh-rate override: supported when the display exposes more than one mode.
        try {
            refreshOverride = windowManager.defaultDisplay.supportedModes.size > 1
        } catch (_: Exception) {
            // ignore
        }

        mapOf(
            "gameMode" to (gameMode ?: ""),
            "perfHint" to (perfHint ?: ""),
            "refreshOverride" to refreshOverride.toString(),
        )
    }

    private fun readKernelVersion(): String {
        return try {
            BufferedReader(FileReader("/proc/version")).use { reader ->
                reader.readLine() ?: "unknown"
            }
        } catch (_: Exception) {
            "unavailable"
        }
    }

    companion object {
        fun create(context: Context): DeviceScanner {
            return DeviceScanner(context)
        }
    }
}

/**
 * ScanManager — owns the scan lifecycle and exposes results via callbacks.
 */
class ScanManager private constructor(
    private val context: Context
) {

    private var isScanning = false
    private var currentProfile: DeviceProfile? = null
    private val stageListeners = mutableListOf<(StageResult) -> Unit>()
    private val completionListeners = mutableListOf<(DeviceProfile) -> Unit>()

    fun addStageListener(listener: (StageResult) -> Unit) {
        stageListeners.add(listener)
    }

    fun addCompletionListener(listener: (DeviceProfile) -> Unit) {
        completionListeners.add(listener)
    }

    /**
     * Coroutine-friendly entry point. Runs the 10-stage scan and notifies listeners.
     */
    suspend fun startScanSuspend(): DeviceProfile {
        if (isScanning) return currentProfile ?: DeviceScanner(context).scanFullDevice()
        isScanning = true

        val scanner = DeviceScanner(context, object : ScanListener {
            override fun onStageResult(result: StageResult) {
                stageListeners.forEach { it(result) }
            }
            override fun onScanComplete(profile: DeviceProfile) {
                currentProfile = profile
                completionListeners.forEach { it(profile) }
            }
        })

        return try {
            scanner.scanFullDevice()
        } finally {
            isScanning = false
        }
    }

    fun getCurrentProfile(): DeviceProfile? = currentProfile
    fun isScanning(): Boolean = isScanning

    companion object {
        @Volatile private var instance: ScanManager? = null
        fun get(context: Context): ScanManager {
            return instance ?: synchronized(this) {
                instance ?: ScanManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
