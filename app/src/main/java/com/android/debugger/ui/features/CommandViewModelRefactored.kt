package com.android.debugger.ui.features

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.CommandHandler
import com.android.debugger.develop.CommandResult
import com.android.debugger.develop.HistoryKey
import com.android.debugger.develop.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Refactored CommandViewModel following clean architecture principles:
 * - Single Responsibility: Focused on command execution coordination
 * - Open/Closed: Easy to extend with new command types
 * - Dependency Inversion: Depends on abstractions (CommandHandler)
 * - DRY: Common patterns extracted
 */
class CommandViewModelRefactored(
    application: Application,
    private val cmdHandler: CommandHandler = CommandHandler(),
    private val fileResultHandler: FileResultCallback? = null
) : BaseViewModel<CommandState>(application, CommandState.Initial), HistoryHandler {

    // Input states consolidated
    private val _command = mutableStateOf("")
    val command: State<String> = _command

    private val _keycode = mutableStateOf("")
    val keycode: State<String> = _keycode

    private val _propertyKey = mutableStateOf("")
    val propertyKey: State<String> = _propertyKey

    private val _propertyValue = mutableStateOf("")
    val propertyValue: State<String> = _propertyValue

    private var currentOutputFile: File? = null

    private val historyHandler: HistoryHandler = DefaultHistoryHandler(
        HistoryKey.HISTORY_CMD_STORE_KEY,
        getApplication(),
        viewModelScope
    )

    init {
        fileResultHandler?.setCallback(::handleFileResult)
    }

    override val history: StateFlow<List<Item>> = historyHandler.history
    override fun onHistoryUpdate(update: HistoryUpdate) = historyHandler.onHistoryUpdate(update)
    override fun getExportableFile(): File? = currentOutputFile
    override fun showError(message: String) = updateContent(CommandState.Error(message))

    // ===== Public API =====

    fun executeCommand() = executeCommandInternal(
        input = _command.value,
        emptyErrorMsg = MSG_COMMAND_EMPTY,
        addToHistory = true
    ) { cmdHandler.runShellCommand(it) }

    fun sendKeyEvent() {
        val keycodeStr = _keycode.value
        if (keycodeStr.isEmpty()) {
            showError(MSG_KEYCODE_EMPTY)
            return
        }

        val keycode = keycodeStr.toIntOrNull()
        if (keycode == null) {
            showError(MSG_KEYCODE_INVALID)
            return
        }

        executeCommandInternal(
            input = "input keyevent $keycode",
            emptyErrorMsg = null,
            addToHistory = true
        ) { cmdHandler.sendKeyEvent(keycode) }
    }

    fun setSystemProperty() = executeSystemPropertyCommand(
        key = _propertyKey.value,
        value = _propertyValue.value
    ) { key, value -> cmdHandler.setSystemProperty(getApplication(), key, value ?: "") }

    fun getSystemProperty() = executeSystemPropertyCommand(
        key = _propertyKey.value,
        value = null
    ) { key, _ ->
        cmdHandler.getSystemProperty(key).also { result ->
            if (result is CommandResult.Success) {
                _propertyValue.value = result.output.trim()
            }
        }
    }

    fun startLogging() {
        viewModelScope.launch(Dispatchers.IO) {
            val logFile = cmdHandler.startSavingLog()
            currentOutputFile = logFile
            showError(if (logFile != null) "Logging started: ${logFile.name}" else "Failed to start logging")
        }
    }

    fun stopLogging() {
        cmdHandler.stopSavingLog()
        showError("Logging stopped")
    }

    // Update methods
    fun updateCommand(newCommand: String) { _command.value = newCommand }
    fun updateKeycode(newKeycode: String) { _keycode.value = newKeycode }
    fun updatePropertyKey(newKey: String) { _propertyKey.value = newKey }
    fun updatePropertyValue(newValue: String) { _propertyValue.value = newValue }

    // ===== Private Helpers =====

    /**
     * Common pattern for executing commands with error handling.
     * This eliminates duplication across command types.
     */
    private fun <T> executeCommandInternal(
        input: T,
        emptyErrorMsg: String?,
        addToHistory: Boolean,
        executor: suspend (T) -> CommandResult
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            // Validation
            if (emptyErrorMsg != null && input.toString().isEmpty()) {
                showError(emptyErrorMsg)
                return@launch
            }

            // Add to history
            if (addToHistory) {
                onHistoryUpdate(HistoryUpdate.Add(input.toString()))
            }

            // Execute and handle result
            when (val result = executor(input)) {
                is CommandResult.Success -> handleSuccess(input.toString(), result)
                is CommandResult.Error -> handleError(result)
            }
        }
    }

    private fun executeSystemPropertyCommand(
        key: String,
        value: String?,
        executor: suspend (String, String?) -> CommandResult
    ) {
        if (key.isEmpty()) {
            showError(MSG_PROPERTY_KEY_EMPTY)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            when (val result = executor(key, value)) {
                is CommandResult.Success -> showError("✓ ${result.output}")
                is CommandResult.Error -> showError("✗ ${result.error}")
            }
        }
    }

    private fun handleSuccess(command: String, result: CommandResult.Success) {
        val output = result.output.ifEmpty { MSG_NO_OUTPUT }
        updateContent(CommandState.CommandContent(command, "$MSG_SUCCESS\n\n$output"))
        saveOutputToFile(command, output)
    }

    private fun handleError(result: CommandResult.Error) {
        val errorMsg = if (result.output.isNotEmpty()) {
            "$MSG_FAILED\n\nOutput: ${result.output}\nError: ${result.error}"
        } else {
            "$MSG_FAILED: ${result.error}"
        }
        showError(errorMsg)
    }

    private fun saveOutputToFile(command: String, output: String) {
        try {
            val outputDir = getApplication<Application>().getExternalFilesDir(null)
            val fileName = "${FILE_PREFIX}${System.currentTimeMillis()}.txt"
            currentOutputFile = File(outputDir, fileName)

            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val content = buildString {
                append("Command: $command\n")
                append("Timestamp: ${dateFormat.format(Date())}\n")
                append("---\n\n$output")
            }

            currentOutputFile?.writeText(content)
        } catch (e: Exception) {
            // Log error if needed, but don't crash
        }
    }

    private fun handleFileResult(file: File) {
        viewModelScope.launch {
            currentOutputFile = file
            val message = "${file.name} is saved in ${file.parent}"
            onHistoryUpdate(HistoryUpdate.Add(message))
            showError("✓ $message")
        }
    }

    // ===== Constants =====
    companion object {
        private const val MSG_COMMAND_EMPTY = "Command cannot be empty"
        private const val MSG_KEYCODE_EMPTY = "Keycode cannot be empty"
        private const val MSG_KEYCODE_INVALID = "Invalid keycode. Please enter a number (e.g., 4 for BACK, 3 for HOME)"
        private const val MSG_PROPERTY_KEY_EMPTY = "Property key cannot be empty"
        private const val MSG_NO_OUTPUT = "(No output)"
        private const val MSG_SUCCESS = "✓ Command executed successfully"
        private const val MSG_FAILED = "✗ Command failed"

        private const val FILE_PREFIX = "command_output_"
    }
}

/**
 * Abstraction for file result handling.
 * This replaces the singleton and makes testing easier.
 */
interface FileResultCallback {
    fun setCallback(callback: (File) -> Unit)
}