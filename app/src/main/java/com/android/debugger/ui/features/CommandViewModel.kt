package com.android.debugger.ui.features

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.CommandHandler
import com.android.debugger.develop.HistoryKey
import com.android.debugger.develop.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class CommandState {
    object Initial : CommandState()
    data class CommandContent(val cmd: String, val content: String) : CommandState()
    data class Error(val message: String) : CommandState()
}

class CommandViewModel(application: Application) :
    BaseViewModel<CommandState>(application, CommandState.Initial), HistoryHandler {
    private val _command = mutableStateOf("")
    val command: State<String> = _command

    // For input event
    private val _keycode = mutableStateOf("")
    val keycode: State<String> = _keycode

    // For system property
    private val _propertyKey = mutableStateOf("")
    val propertyKey: State<String> = _propertyKey

    private val _propertyValue = mutableStateOf("")
    val propertyValue: State<String> = _propertyValue

    private val cmdHandler = CommandHandler()
    private var currentOutputFile: File? = null

    private val historyHandler: HistoryHandler = DefaultHistoryHandler(
        HistoryKey.HISTORY_CMD_STORE_KEY,
        getApplication(),
        viewModelScope
    )

    init {
        android.util.Log.d("CommandViewModel", "CommandViewModel init called")
        // Register to receive screen recording results
        com.android.debugger.util.ScreenRecordResultHandler.setCallback { file ->
            android.util.Log.d("CommandViewModel", "Callback received in ViewModel for file: ${file.absolutePath}")
            onScreenRecordResult(file)
        }
    }

    override val history: StateFlow<List<Item>>
        get() = historyHandler.history

    override fun onHistoryUpdate(update: HistoryUpdate) {
        historyHandler.onHistoryUpdate(update)
    }

    // Provide file for export - will be the command output file when implemented
    override fun getExportableFile(): File? = currentOutputFile

    // Show error messages
    override fun showError(message: String) {
        updateContent(CommandState.Error(message))
    }

    fun executeCommand() {
        viewModelScope.launch(Dispatchers.IO) {
            val command = _command.value
            if (command.isEmpty()) {
                showError("Command cannot be empty")
                return@launch
            }

            onHistoryUpdate(HistoryUpdate.Add(command))

            val result = cmdHandler.runShellCommand(command)
            when (result) {
                is com.android.debugger.develop.CommandResult.Success -> {
                    val output = result.output.ifEmpty { "(No output)" }
                    updateContent(CommandState.CommandContent(command, "✓ Command executed successfully\n\n$output"))

                    // Save output to file for export
                    saveOutputToFile(command, output)

                    android.util.Log.d("CommandViewModel", "Command succeeded: $output")
                }
                is com.android.debugger.develop.CommandResult.Error -> {
                    val errorMsg = if (result.output.isNotEmpty()) {
                        "✗ Command failed\n\nOutput: ${result.output}\nError: ${result.error}"
                    } else {
                        "✗ Command failed: ${result.error}"
                    }
                    showError(errorMsg)
                    android.util.Log.e("CommandViewModel", "Command failed: ${result.error}")
                }
            }
        }
    }

    private fun saveOutputToFile(command: String, output: String) {
        try {
            val outputDir = getApplication<android.app.Application>().getExternalFilesDir(null)
            val fileName = "command_output_${System.currentTimeMillis()}.txt"
            currentOutputFile = File(outputDir, fileName)

            val content = "Command: $command\n" +
                    "Timestamp: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}\n" +
                    "---\n\n$output"

            currentOutputFile?.writeText(content)
            android.util.Log.d("CommandViewModel", "Output saved to: ${currentOutputFile?.absolutePath}")
        } catch (e: Exception) {
            android.util.Log.e("CommandViewModel", "Failed to save output to file", e)
        }
    }

    fun updateCommand(newCommand: String) {
        _command.value = newCommand
    }

    fun updateKeycode(newKeycode: String) {
        _keycode.value = newKeycode
    }

    fun sendKeyEvent() {
        viewModelScope.launch(Dispatchers.IO) {
            val keycodeStr = _keycode.value
            if (keycodeStr.isEmpty()) {
                showError("Keycode cannot be empty")
                return@launch
            }

            val keycode = keycodeStr.toIntOrNull()
            if (keycode == null) {
                showError("Invalid keycode. Please enter a number (e.g., 4 for BACK, 3 for HOME)")
                return@launch
            }

            onHistoryUpdate(HistoryUpdate.Add("input keyevent $keycode"))

            when (val result = cmdHandler.sendKeyEvent(keycode)) {
                is com.android.debugger.develop.CommandResult.Success -> {
                    showError("✓ Key event sent: $keycode")
                    android.util.Log.d("CommandViewModel", "Key event sent: $keycode")
                }
                is com.android.debugger.develop.CommandResult.Error -> {
                    showError("✗ Failed to send key event: ${result.error}")
                    android.util.Log.e("CommandViewModel", "Key event failed: ${result.error}")
                }
            }
        }
    }

    fun updatePropertyKey(newKey: String) {
        _propertyKey.value = newKey
    }

    fun updatePropertyValue(newValue: String) {
        _propertyValue.value = newValue
    }

    fun setSystemProperty() {
        viewModelScope.launch(Dispatchers.IO) {
            val key = _propertyKey.value
            val value = _propertyValue.value
            if (key.isNotEmpty()) {
                when (val result = cmdHandler.setSystemProperty(getApplication(), key, value)) {
                    is com.android.debugger.develop.CommandResult.Success -> {
                        showError("✓ ${result.output}")
                    }
                    is com.android.debugger.develop.CommandResult.Error -> {
                        showError("✗ ${result.error}")
                    }
                }
            } else {
                showError("Property key cannot be empty")
            }
        }
    }

    fun getSystemProperty() {
        viewModelScope.launch(Dispatchers.IO) {
            val key = _propertyKey.value
            if (key.isNotEmpty()) {
                when (val result = cmdHandler.getSystemProperty(key)) {
                    is com.android.debugger.develop.CommandResult.Success -> {
                        val propertyValue = result.output.trim()
                        _propertyValue.value = propertyValue
                        showError("✓ Property value: $propertyValue")
                    }
                    is com.android.debugger.develop.CommandResult.Error -> {
                        showError("✗ ${result.error}")
                    }
                }
            } else {
                showError("Property key cannot be empty")
            }
        }
    }

    fun onScreenshotResult(file: File) {
        currentOutputFile = file
        showError("✓ Screenshot saved: ${file.name}")
    }

    fun onScreenRecordResult(file: File) {
        android.util.Log.d("CommandViewModel", "onScreenRecordResult called with file: ${file.absolutePath}")
        viewModelScope.launch {
            android.util.Log.d("CommandViewModel", "Inside coroutine, adding to history")
            currentOutputFile = file
            val message = "${file.name} is saved in ${file.parent}"
            onHistoryUpdate(HistoryUpdate.Add(message))
            showError("✓ $message")
            android.util.Log.d("CommandViewModel", "History updated with message: $message")
        }
    }

    fun startLogging() {
        viewModelScope.launch(Dispatchers.IO) {
            val logFile = cmdHandler.startSavingLog()
            if (logFile != null) {
                currentOutputFile = logFile
                showError("Logging started: ${logFile.name}")
            } else {
                showError("Failed to start logging")
            }
        }
    }

    fun stopLogging() {
        cmdHandler.stopSavingLog()
        showError("Logging stopped")
    }
}