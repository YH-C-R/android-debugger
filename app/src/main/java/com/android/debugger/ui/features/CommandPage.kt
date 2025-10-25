package com.android.debugger.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.EditBarActions
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.theme.DebuggerTheme

class CommandViewModel : ViewModel() {
    private val _command = mutableStateOf("")
    val command: State<String> = _command

    private val _history = mutableStateListOf<String>()
    val cmd_history: List<String> = _history

    fun updateCommand(newCommand: String) {
        _command.value = newCommand
    }

    fun executeCommand() {
        if (_command.value.isNotBlank()) {
            _history.add(_command.value)
        }
    }
}

@Composable
fun CommandScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CommandEdit()
    }
}

@Composable
fun CommandEdit(viewModel: CommandViewModel = viewModel()) {
    val command by viewModel.command
    val history = viewModel.cmd_history
    val editBarAdapter = object : EditBarActions {
        override fun onEditChanged(newText: String) {
            viewModel.updateCommand(newText)
        }

        override fun onRunClick() {
            viewModel.executeCommand()
        }

        override fun onMenuItemDeleted(item: Item) {
            TODO("Not yet implemented")
        }

        override fun onMenuItemSelected(item: Item) {
            TODO("Not yet implemented")
        }

        override fun onMenuItemFavorite(item: Item) {
            TODO("Not yet implemented")
        }

    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card {
            EditBar(
                hint = stringResource(R.string.edit_command_hint),
                editContent = command,
                editBarActions = editBarAdapter,
                Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 2: History Output
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("History Output")
                // TODO: Populate with actual history
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 3: QR Code
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ExportButton(modifier = Modifier.align(Alignment.CenterEnd), onClick = {})
                Box( // for qrcode
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color.White)
                        .align(Alignment.Center)
                )
            }
        }
    }
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun Command() {
    DebuggerTheme {
        CommandEdit()
    }
}
