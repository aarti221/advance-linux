package com.nexos.app.optimization

import android.content.Context
import android.os.Build
import com.nexos.app.device-intelligence.model.DeviceProfile
import com.nexos.app.shizuku.ShizukuManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * OptimizationResult — outcome of applying a single optimization operation.
 */
data class OptimizationResult(
    val operationId: String,
    val friendlyName: String,
    val status: OperationStatus,
    val applied: Boolean,
    val reason: String?,
    val verification: VerificationStatus,
    val rollbackAvailable: Boolean,
    val rollbackExecuted: Boolean = false,
    val risk: RiskClassification,
    val requiresShizuku: Boolean,
)

enum class OperationStatus {
    APPLIED, SKIPPED, FAILED, UNSUPPORTED, PERMISSION_REQUIRED
}

enum class VerificationStatus {
    VERIFIED, NOT_VERIFIED, NOT_APPLICABLE
}

/**
 * OptimizationEngine — the NEXOS GAME OPTIMIZER engine.
 *
 * Evaluates device capabilities and selects suitable optimizations.
 * Applies only allowlisted operations from the OperationRegistry.
 * Verifies actual resulting state — never trusts exit code alone.
 * Supports rollback of reversible operations.
 */
class OptimizationEngine private constructor(
    private val context: Context,
    private val shizukuManager: ShizukuManager,
    private val scope: CoroutineScope
) {

    private val logger = android.util.Log

    /**
     * Evaluate which operations are applicable for the given device profile.
     */
    fun evaluateOperations(profile: DeviceProfile): List<OptimizationOperation> {
        return OperationRegistry.getAllOperations().filter { op ->
            op.isSupportedOn(profile, context)
        }
    }

    /**
     * Apply a single optimization operation with verification and rollback support.
     */
    suspend fun applyOperation(
        op: OptimizationOperation,
        args: List<String> = emptyList(),
        userConfirmedHighRisk: Boolean = false
    ): OptimizationResult {
        // Risk check: HIGH risk requires explicit confirmation
        if (op.risk == RiskClassification.HIGH && !userConfirmedHighRisk) {
            return OptimizationResult(
                operationId = op.id,
                friendlyName = op.friendlyName,
                status = OperationStatus.SKIPPED,
                applied = false,
                reason = "High-risk operation requires explicit user confirmation",
                verification = VerificationStatus.NOT_VERIFIED,
                rollbackAvailable = op.rollbackCommand(args) != null,
                risk = op.risk,
                requiresShizuku = op.requiresShizuku,
            )
        }

        // Check support
        // Build a minimal profile for support check (could be passed in)
        if (!isOperationSupported(op)) {
            return OptimizationResult(
                operationId = op.id,
                friendlyName = op.friendlyName,
                status = OperationStatus.UNSUPPORTED,
                applied = false,
                reason = "Operation not supported on this device/configuration",
                verification = VerificationStatus.NOT_VERIFIED,
                rollbackAvailable = false,
                risk = op.risk,
                requiresShizuku = op.requiresShizuku,
            )
        }

        // Check permission for modifying operations
        if (op.classification == OperationClassification.MODIFYING && op.requiredPermission != null) {
            // Permission check delegated to caller; here we note it
        }

        // Execute via Shizuku or directly
        val shellResult = when {
            op.requiresShizuku -> {
                if (!shizukuManager.isPermissionGranted.value) {
                    OptimizationResult(
                        operationId = op.id,
                        friendlyName = op.friendlyName,
                        status = OperationStatus.PERMISSION_REQUIRED,
                        applied = false,
                        reason = "Shizuku permission not granted",
                        verification = VerificationStatus.NOT_VERIFIED,
                        rollbackAvailable = op.rollbackCommand(args) != null,
                        risk = op.risk,
                        requiresShizuku = true,
                    )
                } else {
                    val shizukuResult = shizukuManager.executePrivileged(op.id, args)
                    toOptimizationResult(op, args, shizukuResult)
                }
            }
            else -> {
                withContext(Dispatchers.Default) {
                    SafeShellExecutor.executeDirect(op.id, args)
                }.let { shell ->
                    toOptimizationResult(op, args, shell)
                }
            }
        }

        return shellResult
    }

    private fun toOptimizationResult(
        op: OptimizationOperation,
        args: List<String>,
        shellResult: com.nexos.app.shizuku.PrivilegedShellResult
    ): OptimizationResult {
        val applied = shellResult.success
        val verification = if (applied) {
            if (op.verifyResult(shellResult)) VerificationStatus.VERIFIED
            else VerificationStatus.NOT_VERIFIED
        } else {
            VerificationStatus.NOT_VERIFIED
        }

        return OptimizationResult(
            operationId = op.id,
            friendlyName = op.friendlyName,
            status = if (applied) OperationStatus.APPLIED else OperationStatus.FAILED,
            applied = applied,
            reason = shellResult.error?.takeIf { !applied } ?: null,
            verification = verification,
            rollbackAvailable = op.rollbackCommand(args) != null,
            risk = op.risk,
            requiresShizuku = op.requiresShizuku,
        )
    }

    private fun isOperationSupported(op: OptimizationOperation): Boolean {
        return Build.VERSION.SDK_INT >= op.minApi &&
            (op.maxApi == null || Build.VERSION.SDK_INT <= op.maxApi)
    }

    /**
     * Rollback a previously applied operation, if reversible.
     */
    suspend fun rollbackOperation(
        op: OptimizationOperation,
        originalArgs: List<String>
    ): OptimizationResult {
        val rollbackCmd = op.rollbackCommand(originalArgs)
        if (rollbackCmd == null) {
            return OptimizationResult(
                operationId = op.id,
                friendlyName = op.friendlyName,
                status = OperationStatus.FAILED,
                applied = false,
                reason = "Operation is not reversible",
                verification = VerificationStatus.NOT_VERIFIED,
                rollbackAvailable = false,
                rollbackExecuted = false,
                risk = op.risk,
                requiresShizuku = op.requiresShizuku,
            )
        }

        val result = when {
            op.requiresShizuku -> {
                shizukuManager.executePrivileged(op.id, rollbackCmd)
                    .let { shell ->
                        toOptimizationResult(op, originalArgs, shell)
                    }
            }
            else -> {
                withContext(Dispatchers.Default) {
                    SafeShellExecutor.executeDirect(op.id, rollbackCmd)
                }.let { shell ->
                    toOptimizationResult(op, originalArgs, shell)
                }
            }
        }

        return result.copy(rollbackExecuted = true)
    }

    /**
     * Apply a batch of operations and return results for each.
     */
    suspend fun applyBatch(
        operations: List<OptimizationOperation>,
        argsByOperation: Map<String, List<String>> = emptyMap(),
        userConfirmedHighRisk: Boolean = false
    ): List<OptimizationResult> {
        val results = mutableListOf<OptimizationResult>()
        for (op in operations) {
            val args = argsByOperation[op.id] ?: emptyList()
            val result = applyOperation(op, args, userConfirmedHighRisk)
            results.add(result)
            // Stop batch on critical failure? No — continue, report all.
        }
        return results
    }

    companion object {
        @Volatile private var instance: OptimizationEngine? = null
        fun get(
            context: Context,
            shizukuManager: ShizukuManager = ShizukuManager.get(context)
        ): OptimizationEngine {
            return instance ?: synchronized(this) {
                instance ?: OptimizationEngine(
                    context.applicationContext,
                    shizukuManager,
                    CoroutineScope(Dispatchers.Main.immediate)
                ).also { instance = it }
            }
        }
    }
}

