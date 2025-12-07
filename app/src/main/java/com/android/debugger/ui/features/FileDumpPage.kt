package com.android.debugger.ui.features

import android.util.Log
import android.util.TypedValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.EditBarActions
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.component.ExportDialog
import com.android.debugger.ui.component.QRCodeDialog
import com.android.debugger.ui.theme.DebuggerTheme
import java.io.File

sealed class Event {
    data class LoadFile(val path: String) : Event()
    data class ToggleFavorite(val itemName: String) : Event()
    data class DeleteItem(val itemName: String) : Event()
    data class ExportRequest(val source: String) : Event()
}

@Composable
fun FileDumpScreen(fileDumpViewModel: FileDumpViewModel = viewModel()) {
    val uiState by fileDumpViewModel.uiState.collectAsState()
    val history by fileDumpViewModel.history.collectAsState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        FileScreenContent(
            uiState = uiState.content,
            history = history,
            onEvent = { event ->
                when (event) {
                    is Event.LoadFile -> {
                        fileDumpViewModel.loadFile(event.path)
                    }

                    is Event.ToggleFavorite -> fileDumpViewModel.onHistoryUpdate(
                        HistoryUpdate.Favorite(event.itemName)
                    )

                    is Event.DeleteItem -> fileDumpViewModel.onHistoryUpdate(
                        HistoryUpdate.Remove(event.itemName)
                    )

                    is Event.ExportRequest -> fileDumpViewModel.onExport(
                        ExportAction.Request(true)
                    )
                }
            }
        )

        // Export dialog
        if (uiState.showExportDialog) {
            ExportDialog(
                onDismiss = { fileDumpViewModel.onExport(ExportAction.Request(false)) },
                onDownloadToLocal = { fileDumpViewModel.onExport(ExportAction.LocalDownload) },
                onShareToOtherDevice = { fileDumpViewModel.onExport(ExportAction.SharedOtherDevice) },
                onShareToCloud = { fileDumpViewModel.onExport(ExportAction.SharedCloud) }
            )
        }

        // WiFi sharing QR code dialog
        uiState.wifiShareInfo?.let { shareInfo ->
            QRCodeDialog(
                wifiShareData = shareInfo,
                onDismiss = { fileDumpViewModel.stopWifiSharing() }
            )
        }
    }
}

@Composable
fun FileScreenContent(
    uiState: FileContentState,
    history: List<Item>,
    onEvent: (Event) -> Unit
) {
    var filePath by remember { mutableStateOf("") }
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)

    // Weight resources (float values)
    val typedValue = TypedValue()
    val context = LocalContext.current
    context.resources.getValue(R.dimen.weight_content_area, typedValue, true)
    val weightContentArea = typedValue.float
    context.resources.getValue(R.dimen.weight_export_area, typedValue, true)
    val weightExportArea = typedValue.float

    // Remember the adapter, recreating only when dependencies (onEvent, history) change
    val editBarAdapter = remember(onEvent, history) {
        object : EditBarActions {
            override fun onEditChanged(newText: String) {
                filePath = newText
            }

            override fun onRunClick() {
                onEvent(Event.LoadFile(filePath))
            }

            override fun onMenuItemDeleted(item: Item) {
                onEvent(Event.DeleteItem(item.record))
            }

            override fun onMenuItemSelected(item: Item) {
                filePath = item.record
            }

            override fun onMenuItemFavorite(item: Item) {
                onEvent(Event.ToggleFavorite(item.record))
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
                hint = stringResource(R.string.edit_file_path_hint),
                editContent = filePath,
                editBarActions = editBarAdapter,
                Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(spacingMedium))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(weightContentArea)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (uiState) {
                        is FileContentState.Initial -> {
                            Text(
                                text = stringResource(R.string.initial_file_message),
                                modifier = Modifier.padding(spacingMedium)
                            )
                        }

                        is FileContentState.Error -> {
                            Text(
                                text = uiState.message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(spacingMedium)
                            )
                        }

                        is FileContentState.FileContent -> {
                            FileContentView(fileName = uiState.name, content = uiState.content)
                        }

                        is FileContentState.DirectoryListing -> {
                            DirectoryListingView(
                                dirName = uiState.name,
                                children = uiState.children,
                                onFileClick = { filePath ->
                                    onEvent(Event.LoadFile(filePath))
                                }
                            )
                        }

                        else -> {
                            Log.d("FileDumpPage", "Unknown state: $uiState")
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
                        onClick = { onEvent(Event.ExportRequest(filePath)) }
                    )
                }
            }
        }
    }
}

@Composable
fun FileContentView(fileName: String, content: String) {
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)
    val spacingSmall = dimensionResource(R.dimen.spacing_small)

    Column(modifier = Modifier.padding(spacingMedium)) {
        Text(
            text = fileName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(spacingSmall))
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text(text = content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun DirectoryListingView(dirName: String, children: List<File>, onFileClick: (String) -> Unit) {
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)
    val spacingSmall = dimensionResource(R.dimen.spacing_small)

    Column(modifier = Modifier.padding(spacingMedium)) {
        Text(
            text = dirName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(spacingSmall))
        LazyColumn {
            if (children.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.directory_empty),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items(children) { file ->
                DirectoryItem(file = file, onClick = { onFileClick(file.absolutePath) })
            }
        }
    }
}

@Composable
fun DirectoryItem(file: File, onClick: () -> Unit) {
    val iconSize = dimensionResource(R.dimen.icon_size_standard)
    val spacingSmall = dimensionResource(R.dimen.spacing_small)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = spacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (file.isDirectory) Icons.Default.ArrowDropDown else Icons.Default.Check,
            contentDescription = if (file.isDirectory) stringResource(R.string.content_desc_directory) else stringResource(
                R.string.content_desc_file
            ),
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.size(spacingSmall))
        Text(text = file.name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun FilePathEditPreview() {
    DebuggerTheme {
        val children = listOf(File("/fake/dir"), File("/fake/file.txt"))
        val state = FileContentState.DirectoryListing("preview", children)
        FileScreenContent(uiState = state, history = emptyList(), onEvent = {})
    }
}
