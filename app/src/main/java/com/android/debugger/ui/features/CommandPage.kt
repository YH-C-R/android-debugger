package com.android.debugger.ui.features

import android.util.TypedValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.EditBarActions
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.component.OneFunctionBar
import com.android.debugger.ui.theme.DebuggerTheme

// Function definition using resource IDs
data class DebugFunction(
    val nameResId: Int,
    val firstButtonResId: Int,
    val secondButtonResId: Int? = null,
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
    // Dimension resources
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)
    val spacingSmall = dimensionResource(R.dimen.spacing_small)

    // Weight resources (float values)
    val typedValue = TypedValue()
    LocalContext.current.resources.getValue(R.dimen.weight_content_area, typedValue, true)
    val weightHistoryOutput = typedValue.float
    LocalContext.current.resources.getValue(R.dimen.weight_export_area, typedValue, true)
    val weightExportArea = typedValue.float

    // Available functions using resource IDs
    val availableFunctions = remember {
        listOf(
            DebugFunction(
                nameResId = R.string.function_input_event,
                firstButtonResId = R.string.button_send,
                needsInput = true
            ),
            DebugFunction(
                nameResId = R.string.function_screenshot,
                firstButtonResId = R.string.button_capture
            ),
            DebugFunction(
                nameResId = R.string.function_system_property,
                firstButtonResId = R.string.button_set,
                secondButtonResId = R.string.button_get,
                needsInput = true
            ),
            DebugFunction(
                nameResId = R.string.function_content_provider,
                firstButtonResId = R.string.button_set,
                secondButtonResId = R.string.button_get,
                needsInput = true
            ),
            DebugFunction(
                nameResId = R.string.function_log,
                firstButtonResId = R.string.button_start,
                secondButtonResId = R.string.button_stop
            )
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
            .padding(spacingMedium),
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

        Spacer(modifier = Modifier.height(spacingMedium))

        // Function Selector
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacingMedium, vertical = spacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedFunction?.let { stringResource(it.nameResId) }
                        ?: stringResource(R.string.select_function),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { functionMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(R.string.select_function_hint)
                    )
                }
            }

            DropdownMenu(
                expanded = functionMenuExpanded,
                onDismissRequest = { functionMenuExpanded = false }
            ) {
                availableFunctions.forEach { function ->
                    DropdownMenuItem(
                        text = { Text(stringResource(function.nameResId)) },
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
            Spacer(modifier = Modifier.height(spacingMedium))
            Card(modifier = Modifier.fillMaxWidth()) {
                OneFunctionBar(
                    hintResId = function.nameResId,
                    firstBtnTextResId = function.firstButtonResId,
                    secondBtnTextResId = function.secondButtonResId,
                    onClick = { onExecute() },
                    editContent = if (function.needsInput) commandText else null,
                    onEditChanged = if (function.needsInput) onCommandChange else null
                )
            }
        }

        Spacer(modifier = Modifier.height(spacingMedium))

        // History Output
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(weightHistoryOutput)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (uiState) {
                        is CommandState.CommandContent -> {
                            // TODO: Display command output
                        }

                        is CommandState.Error -> {
                            // TODO: Display error message
                        }

                        is CommandState.Initial -> {
                            Text(
                                text = stringResource(R.string.initial_command_message),
                                modifier = Modifier.padding(spacingMedium)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weightExportArea)
                ) {
                    ExportButton(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        onClick = { /* TODO: Implement export */ }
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
