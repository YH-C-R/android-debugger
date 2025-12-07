package com.android.debugger.ui.features

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.EditBarActions
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.component.OneFunctionBar
import com.android.debugger.ui.theme.DebuggerTheme

// Function definition
data class DebugFunction(
    val name: String,
    val firstButton: String,
    val secondButton: String? = null,
    val needsInput: Boolean = false
)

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
    // Available functions
    val availableFunctions = remember {
        listOf(
            DebugFunction("Input Event", "Send", needsInput = true),
            DebugFunction("Screenshot", "Capture"),
            DebugFunction("System Property", "Set", "Get", needsInput = true),
            DebugFunction("Content Provider", "Set", "Get", needsInput = true),
            DebugFunction("Log", "Start", "Stop")
        )
    }

    // Selected function state
    var selectedFunction by remember { mutableStateOf<DebugFunction?>(null) }
    var functionMenuExpanded by remember { mutableStateOf(false) }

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

        // Function Selector
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedFunction?.name ?: "Select Function",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { functionMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select function"
                    )
                }
            }

            DropdownMenu(
                expanded = functionMenuExpanded,
                onDismissRequest = { functionMenuExpanded = false }
            ) {
                availableFunctions.forEach { function ->
                    DropdownMenuItem(
                        text = { Text(function.name) },
                        onClick = {
                            selectedFunction = function
                            functionMenuExpanded = false
                        }
                    )
                }
            }
        }

        // Show selected function bar
        selectedFunction?.let { function ->
            Spacer(modifier = Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                OneFunctionBar(
                    hint = function.name,
                    firstBtnText = function.firstButton,
                    secondBtnText = function.secondButton,
                    onClick = { buttonText ->
                        // Handle button click
                        onExecute()
                    },
                    editContent = if (function.needsInput) commandText else null,
                    onEditChanged = if (function.needsInput) onCommandChange else null
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 2: History Output
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.8f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    when(uiState) {
                        is CommandState.CommandContent -> {}
                        is CommandState.Error -> {}
                        is CommandState.Initial -> {
                            Text(
                                text = "Enter or Select required command",
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.2F)
                ) {
                    ExportButton(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        onClick = { }
                    )
                }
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
