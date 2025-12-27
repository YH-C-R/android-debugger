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
import com.android.debugger.ui.component.ExportDialog
import com.android.debugger.ui.component.OneFunctionBar
import com.android.debugger.ui.component.QRCodeDialog
import com.android.debugger.ui.component.SystemPropertyBar
import com.android.debugger.ui.theme.DebuggerTheme

// Function types
enum class FunctionType {
    SIMPLE_BUTTON,

    //    SINGLE_INPUT,
    DUAL_INPUT
}

data class DebugFunction(
    val type: FunctionType,
    val nameResId: Int,
    val firstButtonResId: Int,
    val secondButtonResId: Int? = null,
    val keyHintResId: Int? = null,
    val valueHintResId: Int? = null
)

@Composable
fun CommandScreen(commandViewModel: CommandViewModel = viewModel()) {
    val fullUiState by commandViewModel.uiState.collectAsState()
    val history by commandViewModel.history.collectAsState()
    val context = LocalContext.current
    val activity = context as? com.android.debugger.MainActivity

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CommandEdit(
            viewModel = commandViewModel,
            uiState = fullUiState.content,
            history = history,
            mainActivity = activity
        )

        // Export dialog
        if (fullUiState.showExportDialog) {
            ExportDialog(
                onDismiss = { commandViewModel.onExport(ExportAction.Request(false)) },
                onDownloadToLocal = { commandViewModel.onExport(ExportAction.LocalDownload) },
                onShareToOtherDevice = { commandViewModel.onExport(ExportAction.SharedOtherDevice) },
                onShareToCloud = { commandViewModel.onExport(ExportAction.SharedCloud) }
            )
        }

        // QR Code dialog for WiFi sharing
        if (fullUiState.wifiShareInfo != null) {
            QRCodeDialog(
                onDismiss = { commandViewModel.stopWifiSharing() },
                wifiShareData = fullUiState.wifiShareInfo!!
            )
        }
    }
}

@Composable
fun CommandEdit(
    viewModel: CommandViewModel,
    uiState: CommandState,
    history: List<Item>,
    mainActivity: com.android.debugger.MainActivity?
) {
    // Dimension resources
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)
    val spacingSmall = dimensionResource(R.dimen.spacing_small)

    val typedValue = TypedValue()
    LocalContext.current.resources.getValue(R.dimen.weight_content_area, typedValue, true)
    val weightHistoryOutput = typedValue.float
    LocalContext.current.resources.getValue(R.dimen.weight_export_area, typedValue, true)
    val weightExportArea = typedValue.float

    // Determine button text for screenshot based on service state
    val screenshotButtonResId = if (mainActivity?.isFloatingButtonActive == true) {
        R.string.button_stop
    } else {
        R.string.button_start
    }

    val availableFunctions = remember(screenshotButtonResId) {
        listOf(
            /*
            DebugFunction(
                type = FunctionType.SINGLE_INPUT,
                nameResId = R.string.function_input_event,
                firstButtonResId = R.string.button_send
            ),*/
            DebugFunction(
                type = FunctionType.SIMPLE_BUTTON,
                nameResId = R.string.function_screenshot,
                firstButtonResId = screenshotButtonResId,
                secondButtonResId = null
            ),
            DebugFunction(
                type = FunctionType.DUAL_INPUT,
                nameResId = R.string.function_system_property,
                firstButtonResId = R.string.button_set,
                secondButtonResId = R.string.button_get,
                keyHintResId = R.string.hint_property_key,
                valueHintResId = R.string.hint_property_value
            ),
            DebugFunction(
                type = FunctionType.SIMPLE_BUTTON,
                nameResId = R.string.function_log,
                firstButtonResId = R.string.button_start,
                secondButtonResId = R.string.button_stop
            )
        )
    }

    var selectedFunction by remember { mutableStateOf<DebugFunction?>(null) }
    var functionMenuExpanded by remember { mutableStateOf(false) }

    val editBarAdapter = remember(history, viewModel) {
        object : EditBarActions {
            override fun onEditChanged(newText: String) {
                viewModel.updateCommand(newText)
            }

            override fun onRunClick() {
                viewModel.executeCommand()
            }

            override fun onMenuItemDeleted(item: Item) {
                viewModel.onHistoryUpdate(HistoryUpdate.Remove(item.record))
            }

            override fun onMenuItemSelected(item: Item) {
                viewModel.updateCommand(item.record)
            }

            override fun onMenuItemFavorite(item: Item) {
                viewModel.onHistoryUpdate(HistoryUpdate.Favorite(item.record))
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
                editContent = viewModel.command.value,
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

        // Show selected function bar based on type
        selectedFunction?.let { function ->
            Spacer(modifier = Modifier.height(spacingMedium))
            Card(modifier = Modifier.fillMaxWidth()) {
                when (function.type) {
                    FunctionType.SIMPLE_BUTTON -> {
                        // Determine which function this is
                        val isScreenshot = function.nameResId == R.string.function_screenshot
                        val isLog = function.nameResId == R.string.function_log
                        val startButtonText = stringResource(R.string.button_start)

                        OneFunctionBar(
                            hintResId = function.nameResId,
                            firstBtnTextResId = function.firstButtonResId,
                            secondBtnTextResId = function.secondButtonResId,
                            onClick = { buttonText ->
                                when {
                                    isScreenshot -> {
                                        // Toggle floating button (Start becomes Stop, Stop becomes Start)
                                        mainActivity?.toggleFloatingButton()
                                    }

                                    isLog -> {
                                        if (buttonText == startButtonText) {
                                            viewModel.startLogging()
                                        } else {
                                            viewModel.stopLogging()
                                        }
                                    }
                                }
                            }
                        )
                    }
                    /* TODO: not work for non-privilege implementation
                    FunctionType.SINGLE_INPUT -> {
                        // Check if this is input event function
                        val isInputEvent = function.nameResId == R.string.function_input_event
                        OneFunctionBar(
                            hintResId = function.nameResId,
                            firstBtnTextResId = function.firstButtonResId,
                            secondBtnTextResId = function.secondButtonResId,
                            onClick = {
                                if (isInputEvent) {
                                    viewModel.sendKeyEvent()
                                } else {
                                    viewModel.executeCommand()
                                }
                            },
                            editContent = if (isInputEvent) viewModel.keycode.value else viewModel.command.value,
                            onEditChanged = {
                                if (isInputEvent) {
                                    viewModel.updateKeycode(it)
                                } else {
                                    viewModel.updateCommand(it)
                                }
                            }
                        )
                    }*/
                    FunctionType.DUAL_INPUT -> {
                        SystemPropertyBar(
                            keyHintResId = function.keyHintResId!!,
                            valueHintResId = function.valueHintResId!!,
                            setBtnTextResId = function.firstButtonResId,
                            getBtnTextResId = function.secondButtonResId!!,
                            keyValue = viewModel.propertyKey.value,
                            propertyValue = viewModel.propertyValue.value,
                            onKeyChanged = { viewModel.updatePropertyKey(it) },
                            onValueChanged = { viewModel.updatePropertyValue(it) },
                            onSetClick = { viewModel.setSystemProperty() },
                            onGetClick = { viewModel.getSystemProperty() }
                        )
                    }
                }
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
                            Text(
                                text = uiState.content,
                                modifier = Modifier.padding(spacingMedium)
                            )
                        }

                        is CommandState.Error -> {
                            Text(
                                text = uiState.message,
                                modifier = Modifier.padding(spacingMedium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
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
                        onClick = { viewModel.onExport(ExportAction.Request(true)) }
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
        CommandScreen()
    }
}
