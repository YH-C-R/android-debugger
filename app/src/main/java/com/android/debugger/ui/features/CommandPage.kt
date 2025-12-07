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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.EditBarActions
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.theme.DebuggerTheme

@Composable
fun CommandScreen(commandViewModel: CommandViewModel = viewModel()) {
    val uiState by commandViewModel.uiState.collectAsState()
    val history by commandViewModel.history.collectAsState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CommandEdit(
            uiState = uiState.content,
            history = history,
            commandText = commandViewModel.command.value,
            onCommandChange = { commandViewModel.updateCommand(it) },
            onExecute = { commandViewModel.executeCommand() },
            onHistoryUpdate = { commandViewModel.onHistoryUpdate(it) }
        )
    }
}

@Composable
fun CommandEdit(
    uiState: CommandState,
    history: List<Item>,
    commandText: String,
    onCommandChange: (String) -> Unit,
    onExecute: () -> Unit,
    onHistoryUpdate: (HistoryUpdate) -> Unit
) {
    val editBarAdapter = remember(history, onCommandChange, onExecute, onHistoryUpdate) {
        object : EditBarActions {
            override fun onEditChanged(newText: String) {
                onCommandChange(newText)
            }

            override fun onRunClick() {
                onExecute()
            }

            override fun onMenuItemDeleted(item: Item) {
                onHistoryUpdate(HistoryUpdate.Remove(item.record))
            }

            override fun onMenuItemSelected(item: Item) {
                onCommandChange(item.record)
            }

            override fun onMenuItemFavorite(item: Item) {
                onHistoryUpdate(HistoryUpdate.Favorite(item.record))
            }

            override fun getMenuItem(): List<Item> {
                return history
            }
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
                editContent = commandText,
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
        CommandEdit(
            uiState = CommandState.Initial,
            history = emptyList(),
            commandText = "",
            onCommandChange = {},
            onExecute = {},
            onHistoryUpdate = {}
        )
    }
}
