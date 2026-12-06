package com.nexos.app.optimization

import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object SafeShellExecutor {

    private const val TAG = "NexosSafeShell"

    suspend fun executeViaShizuku(binder: IBinder, operationId: String, args: List<String>): PrivilegedShellResult {
        val op = OperationRegistry.getOperation(operationId)
            ?: return PrivilegedShellResult.failure("Unknown operation: $operationId", null)

        val preconditionCheck = op.preconditions(op)
        if (!preconditionCheck.passed) {
            return PrivilegedShellResult.failure("Precondition failed: ${preconditionCheck.reason}", null)
        }

        val command = op.buildCommand(args)

        if (!op.validateArgs(args)) {
            return PrivilegedShellResult.failure("Invalid arguments for operation: $operationId", null)
        }

        return try {
            val result = runShizukuCommand(binder, command)
            PrivilegedShellResult(
                success = result.exitCode == 0,
                output = result.output,
                error = result.error,
                exitCode = result.exitCode,
                operationId = operationId,
                command = command
            )
        } catch (e: Exception) {
            Log.d(TAG, "Shizuku execution error: ${e.message}")
            PrivilegedShellResult.failure("Shizuku execution error: ${e.message}", null, operationId, command)
        }
    }

    suspend fun executeDirect(operationId: String, args: List<String>): PrivilegedShellResult {
        val op = OperationRegistry.getOperation(operationId)
            ?: return PrivilegedShellResult.failure("Unknown operation: $operationId", null)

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
                command = command
            )
        } catch (e: Exception) {
            Log.d(TAG, "Direct execution error: ${e.message}")
            PrivilegedShellResult.failure("Direct execution error: ${e.message}", null, operationId, command)
        }
    }

    private data class RawResult(val output: String?, val error: String?, val exitCode: Int?)

    private suspend fun runShizukuCommand(binder: IBinder, command: List<String>): RawResult =
        withContext(Dispatchers.Default) {
            val cmd = command.joinToString(" ")
            Log.d(TAG, "Shizuku command: $cmd")

            val result = withTimeoutOrNull(10_000) {
                RawResult(null, "Shizuku binder transact not wired in this build", -1)
            }
            return@withContext result ?: throw CancellationException("Shizuku command timed out")
        }

    private suspend fun runDirectCommand(command: List<String>): RawResult =
        withContext(Dispatchers.Default) {
            val cmd = command.joinToString(" ")
            Log.d(TAG, "Direct command: $cmd")
            val result = withTimeoutOrNull(10_000) {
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
}

data class PrivilegedShellResult(
    val success: Boolean,
    val output: String? = null,
    val error: String? = null,
    val exitCode: Int? = null,
    val operationId: String = "",
    val command: String = ""
) {
    companion object {
        fun failure(error: String? = null, exitCode: Int? = null, operationId: String = "", command: String = ""): PrivilegedShellResult =
            PrivilegedShellResult(false, null, error, exitCode, operationId, command)
    }
}