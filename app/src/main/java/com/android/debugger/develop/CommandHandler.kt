package com.android.debugger.develop

import android.content.Context
import android.os.Environment
import android.provider.Settings
import android.util.Log
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class CommandResult {
    data class Success(val output: String) : CommandResult()
    data class Error(val error: String, val output: String = "") : CommandResult()
}

class CommandHandler {
    private val tag = "CommandHandler"
    private var logProcess: Process? = null

    /**
     * Execute a shell command and return the result
     */
    fun runShellCommand(command: String): CommandResult {
        return try {
            val process = Runtime.getRuntime().exec(command)

            // Read standard output
            val outputReader = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            var line: String?
            while (outputReader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }

            // Read error output
            val errorReader = BufferedReader(InputStreamReader(process.errorStream))
            val error = StringBuilder()
            while (errorReader.readLine().also { line = it } != null) {
                error.append(line).append("\n")
            }

            // Wait for process to complete
            val exitCode = process.waitFor()

            val outputStr = output.toString()
            val errorStr = error.toString()

            if (exitCode == 0 && errorStr.isEmpty()) {
                Log.i(tag, "Command success: $command\nOutput: $outputStr")
                CommandResult.Success(outputStr)
            } else {
                Log.w(tag, "Command error: $command\nError: $errorStr\nOutput: $outputStr")
                CommandResult.Error(errorStr, outputStr)
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to execute command: $command", e)
            CommandResult.Error("Exception: ${e.message}")
        }
    }

    /**
     * Send a key event using input keyevent command
     * @param keycode The keycode to send (e.g., 4 for BACK, 3 for HOME)
     */
    fun sendKeyEvent(keycode: Int): CommandResult {
        val command = "input keyevent $keycode"
        Log.d(tag, "Sending key event: $keycode")
        return runShellCommand(command)
    }

    /**
     * Get a system property value
     * @param key The property key (e.g., "ro.build.version.release")
     */
    fun getSystemProperty(key: String): CommandResult {
        val command = "getprop $key"
        Log.d(tag, "Getting system property: $key")
        return runShellCommand(command)
    }

    /**
     * Set a system property value
     * Note: Requires ROOT access. Will fail on non-rooted devices.
     * @param key The property key
     * @param value The value to set
     */
    fun setSystemProperty(context: Context, key: String, value: String): CommandResult {
        // Try with root first
        val rootCommand = "su -c \"setprop $key $value\""
        Log.d(tag, "Attempting to set system property with root: $key = $value")

        val result = runShellCommand(rootCommand)

        return when (result) {
            is CommandResult.Success -> {
                Log.i(tag, "System property set successfully (root)")
                CommandResult.Success("Property set: $key = $value")
            }
            is CommandResult.Error -> {
                Log.e(tag, "Failed to set system property. Device may not be rooted.")
                CommandResult.Error(
                    "Failed to set property. This requires root access.\n" +
                    "Error: ${result.error}",
                    result.output
                )
            }
        }
    }

    /**
     * Start saving logcat to a file
     * @return File where logs are being saved, or null if failed
     */
    fun startSavingLog(): File? {
        return try {
            stopSavingLog()

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val logFile = File(downloadsDir, "debugger_log_$timestamp.txt")

            val command = "logcat -v time > ${logFile.absolutePath}"
            logProcess = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))

            Log.d(tag, "Started saving logs to: ${logFile.absolutePath}")
            logFile
        } catch (e: Exception) {
            Log.e(tag, "Failed to start saving logs", e)
            null
        }
    }

    /**
     * Stop saving logcat
     */
    fun stopSavingLog() {
        logProcess?.destroy()
        logProcess = null
        Log.d(tag, "Stopped saving logs")
    }

    /**
     * Take a screenshot and save to Downloads
     * @return File of the screenshot, or null if failed
     */
    fun takeScreenShot(): File? {
        return try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val screenshotFile = File(downloadsDir, "screenshot_$timestamp.png")

            // Take screenshot using screencap command
            val command = "screencap -p ${screenshotFile.absolutePath}"
            val result = runShellCommand(command)

            when (result) {
                is CommandResult.Success -> {
                    if (screenshotFile.exists()) {
                        Log.d(tag, "Screenshot saved to: ${screenshotFile.absolutePath}")
                        screenshotFile
                    } else {
                        Log.e(tag, "Screenshot command succeeded but file not found")
                        null
                    }
                }

                is CommandResult.Error -> {
                    Log.e(tag, "Screenshot failed: ${result.error}")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed to take screenshot", e)
            null
        }
    }
}