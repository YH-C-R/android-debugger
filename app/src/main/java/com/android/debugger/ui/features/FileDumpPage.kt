package com.android.debugger.ui.features

import android.util.Log
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.theme.DebuggerTheme
import java.io.File


data class Event(val type: Int, val value: String)

const val EVENT_LOAD_FILE = 1
const val EVENT_TOGGLE_FAVORITE = 2
const val EVENT_DELETE_ITEM = 3

@Composable
fun FileDumpScreen(fileDumpViewModel: FileDumpViewModel = viewModel()) {
    val uiState by fileDumpViewModel.uiState.collectAsState()
    val history by fileDumpViewModel.history.collectAsState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        FileScreenContent(
            uiState = uiState,
            history = history,
            onEvent = { event ->
                when (event.type) {
                    EVENT_LOAD_FILE -> fileDumpViewModel.loadFile(event.value)
                    EVENT_TOGGLE_FAVORITE -> fileDumpViewModel.onToggleFavorite(event.value)
                    EVENT_DELETE_ITEM -> fileDumpViewModel.onDeleteItem(event.value)
                    else -> Log.e("FDP", "Unknown event type: ${event.type}")
                }
            }
        )
    }
}

@Composable
fun FileScreenContent(
    uiState: FileScreenUiState,
    history: List<Item>,
    onEvent: (Event) -> Unit,
) {
    var filePath by remember { mutableStateOf("") }
    var historyMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card {
            Box(modifier = Modifier.fillMaxWidth()) { // This Box is the anchor
                EditBar(
                    value = filePath,
                    onValueChange = { filePath = it },
                    onRunClick = { onEvent(Event(EVENT_LOAD_FILE, filePath)) },
                    onHistoryList = { historyMenuExpanded = true },
                    hint = stringResource(R.string.edit_file_path_hint),
                    Modifier.fillMaxWidth()
                )

                // This box aligns the menu to the right
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    DropdownMenu(
                        expanded = historyMenuExpanded,
                        onDismissRequest = { historyMenuExpanded = false }
                    ) {
                        if (history.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No history yet") },
                                onClick = { historyMenuExpanded = false }
                            )
                        } else {
                            history.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.record) },
                                    leadingIcon = {
                                        IconButton(onClick = {
                                            onEvent(Event(EVENT_TOGGLE_FAVORITE, item.record))
                                        })
                                        {
                                            Icon(
                                                imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = if (item.isFavorite) "Unmark as favorite" else "Mark as favorite",
                                                tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else Color.Gray
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = {
                                            onEvent(Event(EVENT_DELETE_ITEM, item.record))
                                        }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Delete",
                                            )
                                        }
                                    },
                                    onClick = {
                                        filePath = item.record
                                        historyMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Render content based on the UI state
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
                        onFileClick = { }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 3: QR Code (unchanged)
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
