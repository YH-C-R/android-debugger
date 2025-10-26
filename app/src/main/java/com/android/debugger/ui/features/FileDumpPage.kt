package com.android.debugger.ui.features

import android.content.Context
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.EditBarActions
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.theme.DebuggerTheme
import java.io.File


private const val CONTENT_AREA_WEIGHT = 0.8f
private const val EXPORT_AREA_WEIGHT = 0.2f

sealed class Event {
    data class LoadFile(val path: String) : Event()
    data class ToggleFavorite(val itemName: String) : Event()
    data class DeleteItem(val itemName: String) : Event()
}

@Composable
fun FileDumpScreen(fileDumpViewModel: FileDumpViewModel = viewModel()) {
    val uiState by fileDumpViewModel.uiState.collectAsState()
    val history by fileDumpViewModel.history.collectAsState()
    val showExportDialog by fileDumpViewModel.showExportDialog.collectAsState()
    val shareIntent by fileDumpViewModel.shareIntent.collectAsState()
    val context = LocalContext.current

    // Handle share intent
    LaunchedEffect(shareIntent) {
        shareIntent?.let { intent ->
            context.startActivity(intent)
            fileDumpViewModel.onShareIntentHandled()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        FileScreenContent(
            uiState = uiState,
            history = history,
            onEvent = { event ->
                when (event) {
                    is Event.LoadFile -> fileDumpViewModel.loadFile(event.path)
                    is Event.ToggleFavorite -> fileDumpViewModel.onToggleFavorite(event.itemName)
                    is Event.DeleteItem -> fileDumpViewModel.onDeleteItem(event.itemName)
                }
            },
            onExportClick = { fileDumpViewModel.onExportClick() }
        )

        // Export dialog
        if (showExportDialog) {
            ExportDialog(
                onDismiss = { fileDumpViewModel.onDismissExportDialog() },
                onDownloadToLocal = { fileDumpViewModel.onDownloadToLocal() },
                onShareToOtherDevice = { fileDumpViewModel.onShareToOtherDevice() }
            )
        }
    }
}

@Composable
fun FileScreenContent(
    uiState: FileScreenUiState,
    history: List<Item>,
    onEvent: (Event) -> Unit,
    onExportClick: () -> Unit = {},
) {
    var filePath by remember { mutableStateOf("") }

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
            .padding(16.dp),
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

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(CONTENT_AREA_WEIGHT)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    when (uiState) {
                        is FileScreenUiState.Initial -> {
                            Text(
                                text = "Enter a file path and click Run.",
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        is FileScreenUiState.Error -> {
                            Text(
                                text = uiState.message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        is FileScreenUiState.FileContent -> {
                            FileContentView(fileName = uiState.name, content = uiState.content)
                        }

                        is FileScreenUiState.DirectoryListing -> {
                            DirectoryListingView(
                                dirName = uiState.name,
                                children = uiState.children,
                                onFileClick = { filePath ->
                                    onEvent(Event.LoadFile(filePath))
                                }
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(EXPORT_AREA_WEIGHT)
                ) {
                    ExportButton(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        onClick = onExportClick
                    )
                }
            }

        }
    }
}

@Composable
fun ExportDialog(
    onDismiss: () -> Unit,
    onDownloadToLocal: () -> Unit,
    onShareToOtherDevice: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Files") },
        text = { Text("Choose how you want to export the files:") },
        confirmButton = {
            Column {
                Button(
                    onClick = onDownloadToLocal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Download to Local Storage")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onShareToOtherDevice,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share to Other Device")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun FileContentView(fileName: String, content: String) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = fileName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text(text = content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun DirectoryListingView(dirName: String, children: List<File>, onFileClick: (String) -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = dirName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn {
            if (children.isEmpty()) {
                item {
                    Text(
                        text = "This directory is empty.",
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (file.isDirectory) Icons.Default.ArrowDropDown else Icons.Default.Check,
            contentDescription = if (file.isDirectory) "Directory" else "File",
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(text = file.name, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun FilePathEditPreview() {
    DebuggerTheme {
        val children = listOf(File("/fake/dir"), File("/fake/file.txt"))
        val state = FileScreenUiState.DirectoryListing("preview", children)
        FileScreenContent(uiState = state, history = emptyList(), onEvent = {})
    }
}
