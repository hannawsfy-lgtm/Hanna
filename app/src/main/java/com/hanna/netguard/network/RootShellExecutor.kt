package com.hanna.netguard.network

import com.hanna.netguard.data.model.RootStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.File
import java.io.InputStreamReader

data class ShellResult(
    val exitCode: Int,
    val output: String,
    val error: String
) {
    val isSuccess: Boolean get() = exitCode == 0
}

/**
 * Safely checks for root availability (`su`) and executes privileged commands when authorized.
 * Never attempts to bypass OS security boundaries.
 */
object RootShellExecutor {

    private val commonSuPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/sd/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/data/local/su",
        "/su/bin/su"
    )

    suspend fun detectRootStatus(): RootStatus = withContext(Dispatchers.IO) {
        val binaryExists = commonSuPaths.any { File(it).exists() }
        if (!binaryExists) return@withContext RootStatus.NO_ROOT

        val check = execute("id")
        if (check.isSuccess && check.output.contains("uid=0")) {
            RootStatus.ROOTED
        } else {
            RootStatus.NO_ROOT
        }
    }

    suspend fun execute(command: String): ShellResult = withContext(Dispatchers.IO) {
        var process: Process? = null
        try {
            process = Runtime.getRuntime().exec("su")
            DataOutputStream(process.outputStream).use { os ->
                os.writeBytes("$command\n")
                os.writeBytes("exit\n")
                os.flush()
            }

            val stdout = BufferedReader(InputStreamReader(process.inputStream)).readText()
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val exitCode = process.waitFor()
            ShellResult(exitCode = exitCode, output = stdout.trim(), error = stderr.trim())
        } catch (e: Exception) {
            ShellResult(exitCode = -1, output = "", error = e.message ?: "Root unavailable")
        } finally {
            process?.destroy()
        }
    }
}
