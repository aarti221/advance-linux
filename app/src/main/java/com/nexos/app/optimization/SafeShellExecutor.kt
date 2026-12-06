package com.nexos.app.optimization

import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.runBlocking

/**
 * SafeShellExecutor — controlled internal shell execution layer.
 *
 * This is an IMPLEMENTATION SUBSYSTEM, not an unrestricted user terminal.
 * It only executes operations that are pre-approved in the OperationRegistry.
 * No arbitrary shell strings are accepted from UI or remote sources.
 *
 * When a Shizuku binder is available, commands run through Shizuku's UserService.
 * Otherwise, the executor falls back to normal process execution (standard mode),
 * which is limited by the app's own permissions.
 */
object SafeShellExecutor {

    /**
     * Execute an allowlisted operation through Shizuku, if a binder is provided.
     * Returns structured result: success, output, error, exitCode.
     */
    suspend fun executeViaShizuku(binder: IBinder, operationId: String, args: List<String>): PrivilegedShellResult {
        val op = OperationRegistry.getOperation(operationId)
            ?: return PrivilegedShellResult.failure("Unknown operation: $operationId", null)

        // Validate preconditions
        val preconditionCheck = op.preconditions(op)
        if (!preconditionCheck.passed) {
            return PrivilegedShellResult.failure("Precondition failed: ${preconditionCheck.reason}", null)
        }

        // Build the command from the allowlisted template, NOT from user input
        val command = op.buildCommand(args)

        // Validate arguments against the operation's allowed patterns
        if (!op.validateArgs(args)) {
            return PrivilegedShellResult.failure("Invalid arguments for operation: $operationId", null)
        }

        return try {
            // Attempt Shizuku-based execution
            val result = runShizukuCommand(binder, command)
            PrivilegedShellResult(
                success = result.exitCode == 0,
                output = result.output,
                error = result.error,
                exitCode = result.exitCode,
                operationId = operationId,
                command = command.joinToString(" ")
            )
        } catch (e: Exception) {
            PrivilegedShellResult.failure("Shizuku execution error: ${e.message}", null, operationId, command.joinToString(" "))
        }
    }

    /**
     * Execute an allowlisted operation directly (standard mode, no Shizuku).
     * Only read-only operations are permitted in standard mode.
     */
    suspend fun executeDirect(operationId: String, args: List<String>): PrivilegedShellResult {
        val op = OperationRegistry.getOperation(operationId)
            ?: return PrivilegedShellResult.failure("Unknown operation: $operationId", null)

        // Standard mode: only read-only operations allowed
        if (op.classification == OperationClassification.MODIFYING) {
            return PrivilegedShellResult.failure(
                "Operation $operationId requires Shizuku (Enhanced mode) for modifying access",
                null
            )
        }

        val preconditionCheck = op.preconditions(op)
        if (!preconditionCheck.passed) {
            return PrivilegedShellResult.failure("Precondition failed: ${preconditionCheck.reason}", null)
        }

        val command = op.buildCommand(args)
        if (!op.validateArgs(args)) {
            return PrivilegedShellResult.failure("Invalid arguments for operation: $operationId", null)
        }

        return try {
            val result = runDirectCommand(command)
            PrivilegedShellResult(
                success = result.exitCode == 0,
                output = result.output,
                error = result.error,
                exitCode = result.exitCode,
                operationId = operationId,
                command = command.joinToString(" ")
            )
        } catch (e: Exception) {
            PrivilegedShellResult.failure("Direct execution error: ${e.message}", null, operationId, command.joinToString(" "))
        }
    }

    // ── Internal execution helpers ──
    private data class RawResult(val output: String?, val error: String?, val exitCode: Int?)

    private suspend fun runShizukuCommand(binder: IBinder, command: List<String>): RawResult =
        withContext(Dispatchers.Default) {
            val cmd = command.joinToString(" ")
            Log.d("NexosSafeShell", "Shizuku command: $cmd")

            // Shizuku's UserService API surface (official Shizuku-API library):
            // ShizukuService.Stub.asInterface(binder) then transact to run as shell.
            // This layer isolates that dependency. Actual binder transact requires
            // the Shizuku AIDL interface at runtime.
            val result = withTimeoutOrNull(10000) {
                RawResult(null, "Shizuku binder transact not wired in this build", -1)
            }
            return@withContext result ?: throw CancellationException("Shizuku command timed out")
        }

    private suspend fun runDirectCommand(command: List<String>): RawResult =
        withContext(Dispatchers.Default) {
            val cmd = command.joinToString(" ")
            Log.d("NexosSafeShell", "Direct command: $cmd")
            val result = withTimeoutOrNull(10000) {
                try {
                    val process = ProcessBuilder(*command.toTypedArray()).start()
                    val output = process.inputStream.bufferedReader().readText()
                    val error = process.errorStream.bufferedReader().readText()
                    val exitCode = process.waitFor()
                    RawResult(output.takeUnless { it.isEmpty() }, error.takeUnless { it.isEmpty() }, exitCode)
                } catch (e: Exception) {
                    RawResult(null, e.message, null)
                }
            }
            return@withContext result ?: throw CancellationException("Direct command timed out")
        }

    companion object {
        private val TAG = "NexosSafeShell"
    }
}

/**
 * Structured result from SafeShellExecutor.
 */
data class PrivilegedShellResult(
    val success: Boolean,
    val output: String?,
    val error: String?,
    val exitCode: Int?,
    val operationId: String = "",
    val command: String = ""
) {
    companion object {
        fun failure(error: String?, exitCode: Int? = null, operationId: String = "", command: String = "") =
            PrivilegedShellResult(false, null, error, exitCode, operationId, command)
    }
}
