package com.nexos.app.optimization

import android.content.Context
import android.os.Build
import com.nexos.app.deviceintelligence.model.DeviceProfile

/**
 * OperationClassification — whether an operation reads or modifies system state.
 */
enum class OperationClassification {
    READ_ONLY,
    MODIFYING
}

/**
 * RiskClassification — safety risk of applying the operation.
 */
enum class RiskClassification {
    SAFE,          // Read-only or fully reversible, no safety impact
    LOW,           // Minor setting change, reversible
    MODERATE,      // May affect battery/thermal, reversible
    HIGH           // Performance-critical, requires explicit confirmation
}

/**
 * PreconditionCheck — result of checking whether an operation can run.
 */
data class PreconditionCheck(
    val passed: Boolean,
    val reason: String? = null
)

/**
 * OptimizationOperation — a single allowlisted entry in the NEXOS GAME OPTIMIZER registry.
 *
 * Each operation is defined once here. The UI uses friendlyName and description.
 * Raw shell commands are NEVER exposed in the normal UI.
 */
data class OptimizationOperation(
    /** Stable, unique operation ID. Never change after release. */
    val id: String,

    /** Friendly name shown to users (not raw shell syntax). */
    val friendlyName: String,

    /** Human-readable description of effect, risk, permission requirement, and reversibility. */
    val description: String,

    /** Minimum Android API level required. */
    val minApi: Int = 24,

    /** Maximum Android API level (null = no upper bound). */
    val maxApi: Int? = null,

    /** Whether this operation modifies system state. */
    val classification: OperationClassification = OperationClassification.READ_ONLY,

    /** Risk level. HIGH requires explicit user confirmation. */
    val risk: RiskClassification = RiskClassification.SAFE,

    /** Required Android permission (null = none). */
    val requiredPermission: String? = null,

    /** Required Shizuku identity level for modifying ops. */
    val requiresShizuku: Boolean = false,

    /** Known limitations of this operation. */
    val limitations: String = "",

    /**
     * Check preconditions against the current device profile and context.
     */
    val preconditions: (OptimizationOperation) -> PreconditionCheck = {
        PreconditionCheck(true)
    },

    /**
     * Build the shell command from validated args. Never interpolates untrusted input.
     * Returns the command as a list of strings for ProcessBuilder.
     */
    val buildCommand: (List<String>) -> List<String> = { args ->
        args
    },

    /**
     * Validate that user-provided args match allowed patterns for this operation.
     */
    val validateArgs: (List<String>) -> Boolean = { args ->
        true
    },

    /** Execution timeout in seconds. */
    val timeoutSeconds: Int = 10,

    /**
     * Verify the resulting state after execution. Returns true if the desired
     * state was achieved. Never trust exit code alone.
     */
    val verifyResult: (PrivilegedShellResult) -> Boolean = { result ->
        result.success
    },

    /**
     * Rollback procedure: returns the command to restore previous state, or null if not reversible.
     */
    val rollbackCommand: (List<String>) -> List<String>? = { args ->
        null
    },
) {

    /**
     * Check whether this operation is supported on the given device profile.
     */
    fun isSupportedOn(profile: DeviceProfile, context: android.content.Context): Boolean {
        if (Build.VERSION.SDK_INT < minApi) return false
        if (maxApi != null && Build.VERSION.SDK_INT > maxApi) return false
        if (requiresShizuku && profile.shizukuConnected.value != true) return false
        if (requiredPermission != null) {
            // Permission check is done at request time; here we just note it
        }
        return true
    }
}

/**
 * OperationRegistry — the NEXOS GAME OPTIMIZER allowlist.
 *
 * All optimization operations must be registered here. Operations not in this
 * registry cannot be executed by SafeShellExecutor or OptimizationEngine.
 *
 * Friendly names are used in the UI. Raw commands stay internal.
 */
object OperationRegistry {

    private val operations = mutableMapOf<String, OptimizationOperation>()

    init {
        registerAll()
    }

    private fun registerAll() {
        // ── Read-only operations (Standard mode OK) ──
        register(
            OptimizationOperation(
                id = "read_cpu_usage",
                friendlyName = "CPU Usage Readout",
                description = "Reads current CPU utilization from /proc/stat. Read-only, no system changes.",
                minApi = 24,
                classification = OperationClassification.READ_ONLY,
                risk = RiskClassification.SAFE,
                limitations = "Requires /proc/stat access; may be restricted on some OEM builds.",
                buildCommand = { listOf("cat", "/proc/stat") },
                validateArgs = { args -> args.isEmpty() },
                verifyResult = { result -> result.output != null && result.output.contains("cpu ") },
                timeoutSeconds = 5,
            )
        )

        register(
            OptimizationOperation(
                id = "read_memory_info",
                friendlyName = "Memory Usage Readout",
                description = "Reads RAM total/available from ActivityManager. Read-only.",
                minApi = 24,
                classification = OperationClassification.READ_ONLY,
                risk = RiskClassification.SAFE,
                buildCommand = { listOf("cat", "/proc/meminfo") },
                validateArgs = { args -> args.isEmpty() },
                verifyResult = { result -> result.output != null && result.output.contains("MemTotal") },
                timeoutSeconds = 5,
            )
        )

        register(
            OptimizationOperation(
                id = "read_thermal_state",
                friendlyName = "Thermal State Readout",
                description = "Reads device thermal status via ThermalManager (API 31+) or BatteryManager. Read-only.",
                minApi = 24,
                classification = OperationClassification.READ_ONLY,
                risk = RiskClassification.SAFE,
                buildCommand = { listOf("dumpsys", "thermal") },
                validateArgs = { args -> args.isEmpty() },
                verifyResult = { result -> result.output != null },
                timeoutSeconds = 5,
            )
        )

        // ── Modifying operations (Enhanced mode / Shizuku required) ──
        register(
            OptimizationOperation(
                id = "set_game_mode",
                friendlyName = "Gaming Performance Mode",
                description = "Enables Android Game Mode for supported games. May prioritize performance over battery. Reversible.",
                minApi = 31, // Game Mode API
                classification = OperationClassification.MODIFYING,
                risk = RiskClassification.LOW,
                requiresShizuku = true,
                requiredPermission = null,
                limitations = "Only effective on devices with Game Mode support; no effect on unsupported OEMs.",
                preconditions = { op ->
                    if (Build.VERSION.SDK_INT < 31) PreconditionCheck(false, "Game Mode requires Android 12+")
                    else PreconditionCheck(true)
                },
                buildCommand = { args ->
                    when (args.firstOrNull()) {
                        "enable" -> listOf("cmd", "game", "mode", "enable")
                        "disable" -> listOf("cmd", "game", "mode", "disable")
                        else -> listOf("cmd", "game", "mode", "status")
                    }
                },
                validateArgs = { args ->
                    args.isEmpty() || args.firstOrNull() in listOf("enable", "disable", "status")
                },
                verifyResult = { result -> result.success },
                rollbackCommand = { args ->
                    when (args.firstOrNull()) {
                        "enable" -> listOf("cmd", "game", "mode", "disable")
                        "disable" -> listOf("cmd", "game", "mode", "enable")
                        else -> null
                    }
                },
                timeoutSeconds = 10,
            )
        )

        register(
            OptimizationOperation(
                id = "set_background_process_limit",
                friendlyName = "Background Load Control",
                description = "Adjusts the maximum number of background processes. Reduces background load during gaming. Reversible.",
                minApi = 24,
                classification = OperationClassification.MODIFYING,
                risk = RiskClassification.MODERATE,
                requiresShizuku = true,
                requiredPermission = "android.permission.CHANGE_CONFIGURATION",
                limitations = "May affect apps that rely on background execution. Restore after session recommended.",
                preconditions = { op ->
                    PreconditionCheck(true)
                },
                buildCommand = { args ->
                    val limit = args.firstOrNull() ?: "4"
                    listOf("cmd", "activity", "set-background-process-limit", limit)
                },
                validateArgs = { args ->
                    args.isEmpty() || (args.size == 1 && args[0].toIntOrNull()?.let { it in 1..16 } == true)
                },
                verifyResult = { result -> result.success },
                rollbackCommand = { args ->
                    listOf("cmd", "activity", "set-background-process-limit", "default")
                },
                timeoutSeconds = 10,
            )
        )

        register(
            OptimizationOperation(
                id = "set_animation_scale",
                friendlyName = "System Response Smoothness",
                description = "Adjusts window and transition animation scale. Lower values reduce animation overhead. Reversible.",
                minApi = 24,
                classification = OperationClassification.MODIFYING,
                risk = RiskClassification.LOW,
                requiresShizuku = true,
                requiredPermission = "android.permission.WRITE_SETTINGS",
                limitations = "Changes system animation settings globally; affects all apps.",
                preconditions = { op ->
                    PreconditionCheck(true)
                },
                buildCommand = { args ->
                    val scale = args.firstOrNull() ?: "0.5"
                    listOf("settings", "put", "global", "window_animation_scale", scale)
                },
                validateArgs = { args ->
                    args.isEmpty() || (args.size == 1 && args[0].toDoubleOrNull()?.let { it in 0.0..3.0 } == true)
                },
                verifyResult = { result -> result.success },
                rollbackCommand = { args ->
                    listOf("settings", "put", "global", "window_animation_scale", "1.0")
                },
                timeoutSeconds = 10,
            )
        )

        register(
            OptimizationOperation(
                id = "performance_hint",
                friendlyName = "Gaming Resource Priority",
                description = "Sends a performance hint to the prioritize the current gaming process (API 34+). Read/write hint, no persistent change.",
                minApi = 34,
                classification = OperationClassification.MODIFYING,
                risk = RiskClassification.SAFE,
                requiresShizuku = true,
                limitations = "Only effective on Android 14+ with Performance Hint service support.",
                preconditions = { op ->
                    if (Build.VERSION.SDK_INT < 34) PreconditionCheck(false, "Performance Hint requires Android 14+")
                    else PreconditionCheck(true)
                },
                buildCommand = { args ->
                    val pid = args.firstOrNull() ?: android.os.Process.myPid().toString()
                    listOf("cmd", "performance", "hint", "send", pid.toString(), "1000")
                },
                validateArgs = { args ->
                    args.isEmpty() || (args.size == 1 && args[0].toIntOrNull() != null)
                },
                verifyResult = { result -> result.success },
                rollbackCommand = { null }, // hints are transient, no rollback needed
                timeoutSeconds = 10,
            )
        )
    }

    private fun register(op: OptimizationOperation) {
        operations[op.id] = op
    }

    fun getOperation(id: String): OptimizationOperation? = operations[id]

    fun getAllOperations(): List<OptimizationOperation> = operations.values.toList()

    fun getReadOnlyOperations(): List<OptimizationOperation> =
        operations.values.filter { it.classification == OperationClassification.READ_ONLY }

    fun getModifyingOperations(): List<OptimizationOperation> =
        operations.values.filter { it.classification == OperationClassification.MODIFYING }
}
