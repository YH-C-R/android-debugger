package com.android.debugger.ui.features

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.FileDump
import com.android.debugger.develop.FileInfo
import com.android.debugger.develop.HISTORY_KEY
import com.android.debugger.develop.HistoryData
import com.android.debugger.develop.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed class FileScreenUiState {
    object Initial : FileScreenUiState()
    data class FileContent(val name: String, val content: String) : FileScreenUiState()
    data class DirectoryListing(val name: String, val children: List<File>) : FileScreenUiState()
    data class Error(val message: String) : FileScreenUiState()
}

class FileDumpViewModel(application: Application) : AndroidViewModel(application) {
    private val tag = "FileDumpViewModel"
    private val fileDump = FileDump()
    private val historyData = HistoryData(application)

    private val _uiState = MutableStateFlow<FileScreenUiState>(FileScreenUiState.Initial)
    val uiState: StateFlow<FileScreenUiState> = _uiState.asStateFlow()

    val history: StateFlow<List<Item>> = historyData.fileHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun loadFile(filePath: String) {
        val fileInfo = fileDump.getFileInfo(filePath)

        when (fileInfo) {
            is FileInfo.Error -> _uiState.value = FileScreenUiState.Error(fileInfo.error)
            is FileInfo.Success -> {
                viewModelScope.launch(Dispatchers.IO) {
                    // Add the path to history
                    historyData.addToHistory(HISTORY_KEY.HISTORY_FILE_DATA_STORE_KEY, filePath)

                    val file = fileInfo.file

                    _uiState.value = when {
                        file.isFile -> {
                            val content = try {
                                file.readText()
                            } catch (e: Exception) {
                                "Error reading file content: ${e.message}"
                            }
                            FileScreenUiState.FileContent(file.name, content)
                        }

                        file.isDirectory -> {
                            val children = file.listFiles()?.sorted()?.toList() ?: emptyList()
                            FileScreenUiState.DirectoryListing(file.name, children)
                        }

                        else -> {
                            // This case should ideally not happen if file.exists() is true
                            FileScreenUiState.Error("Unknown file type.")
                        }
                    }
                }
            }
        }
    }

    fun onToggleFavorite(itemName: String) {
        Log.d(tag, "onToggleFavorite: $itemName")
        viewModelScope.launch(Dispatchers.IO) {
            historyData.toggleFavorite(HISTORY_KEY.HISTORY_FILE_DATA_STORE_KEY, itemName)
        }
    }

    fun onDeleteItem(itemName: String) {
        Log.d(tag, "onDeleteItem: $itemName")
        viewModelScope.launch(Dispatchers.IO) {
            historyData.removeFromHistory(HISTORY_KEY.HISTORY_FILE_DATA_STORE_KEY, itemName)
        }
    }

    fun onExport() {
        viewModelScope.launch(Dispatchers.IO) {
            // Implement the export logic here
        }
    }
}
