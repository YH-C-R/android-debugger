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
            onHistoryUpdate(HistoryUpdate.Add(_command.value))
            val result = cmdHandler.runShellCommand(_command.value)
            // TODO: Update UI with result
            // TODO: Update currentOutputFile when command output is saved
        }
    }

    fun updateCommand(newCommand: String) {
        _command.value = newCommand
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

    fun takeScreenshot() {
        viewModelScope.launch(Dispatchers.IO) {
            val screenshotFile = cmdHandler.takeScreenShot()
            if (screenshotFile != null) {
                currentOutputFile = screenshotFile
                showError("Screenshot saved: ${screenshotFile.name}")
            } else {
                showError("Failed to take screenshot")
            }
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