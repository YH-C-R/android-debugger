package com.android.debugger.ui.features

import android.app.Application
import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.CommandHandler
import com.android.debugger.develop.Export
import com.android.debugger.develop.HistoryKey
import com.android.debugger.develop.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class CommandState {
    object Initial : CommandState()
    data class CommandContent(val cmd: String, val content: String) : CommandState()
    data class Error(val message: String) : CommandState()
}

class CommandViewModel(application: Application) :
    BaseViewModel<CommandState>(application, CommandState.Initial), HistoryHandler {
    private val _command = mutableStateOf("")
    val command: State<String> = _command
    private val export = Export()
    private val cmdHandler = CommandHandler();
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

    fun executeCommand() {
        viewModelScope.launch(Dispatchers.IO) {
            Log.d("Ruby", " executeCommand " + _command.value);
            onHistoryUpdate(HistoryUpdate.Add(_command.value))
            cmdHandler.runShellCommand(_command.value)
        }
    }

    override fun onExport(exportAction: ExportAction) {

    }

    fun updateCommand(newCommand: String) {
        _command.value = newCommand
    }
}