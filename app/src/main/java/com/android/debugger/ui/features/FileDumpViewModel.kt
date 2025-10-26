package com.android.debugger.ui.features

import android.app.Application
import android.content.Intent
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.ExportResult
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

    private val _showExportDialog = MutableStateFlow(false)
    val showExportDialog: StateFlow<Boolean> = _showExportDialog.asStateFlow()

    private val _shareIntent = MutableStateFlow<Intent?>(null)
    val shareIntent: StateFlow<Intent?> = _shareIntent.asStateFlow()

    val history: StateFlow<List<Item>> = historyData.fileHistoryFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var currentFileToExport: File? = null

    fun loadFile(filePath: String) {
        val fileInfo = fileDump.getFileInfo(filePath)

        when (fileInfo) {
            is FileInfo.Error -> _uiState.value = FileScreenUiState.Error(fileInfo.error)
            is FileInfo.Success -> {
                viewModelScope.launch(Dispatchers.IO) {
                    // Add the path to history
                    historyData.addToHistory(HISTORY_KEY.HISTORY_FILE_DATA_STORE_KEY, filePath)

                    val file = fileInfo.file
                    currentFileToExport = file // Store for export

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

    fun onExportClick() {
        Log.d("Ruby", "onExportClick");
        // Store current file and show dialog
        val state = _uiState.value
        when (state) {
            is FileScreenUiState.FileContent -> {
                // We need to get the actual file - store the path during loadFile
                _showExportDialog.value = true
            }

            is FileScreenUiState.DirectoryListing -> {
                _showExportDialog.value = true
            }

            else -> {
                _uiState.value = FileScreenUiState.Error("No file loaded to export")
            }
        }
    }

    fun onDismissExportDialog() {
        _showExportDialog.value = false
    }

    fun onDownloadToLocal() {
        _showExportDialog.value = false

        val sourceFile = currentFileToExport ?: run {
            _uiState.value = FileScreenUiState.Error("No file selected for export")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val exportResult = fileDump.collectFilesForExport(sourceFile)

            when (exportResult) {
                is ExportResult.Error -> {
                    _uiState.value = FileScreenUiState.Error(exportResult.error)
                }

                is ExportResult.Success -> {
                    copyFilesToDownloads(exportResult.files)
                }
            }
        }
    }

    fun onShareToOtherDevice() {
        _showExportDialog.value = false

        val sourceFile = currentFileToExport ?: run {
            _uiState.value = FileScreenUiState.Error("No file selected for export")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val exportResult = fileDump.collectFilesForExport(sourceFile)

            when (exportResult) {
                is ExportResult.Error -> {
                    _uiState.value = FileScreenUiState.Error(exportResult.error)
                }

                is ExportResult.Success -> {
                    createShareIntent(exportResult.files)
                }
            }
        }
    }

    private fun copyFilesToDownloads(files: List<File>) {
        try {
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val exportFolder = File(downloadsDir, "DebuggerExport_${System.currentTimeMillis()}")
            exportFolder.mkdirs()

            var copiedCount = 0
            files.forEach { file ->
                val destFile = File(exportFolder, file.name)
                try {
                    file.copyTo(destFile, overwrite = true)
                    copiedCount++
                } catch (e: Exception) {
                    Log.e(tag, "Failed to copy file: ${file.name}", e)
                }
            }

            _uiState.value =
                FileScreenUiState.Error("Downloaded $copiedCount file(s) to ${exportFolder.absolutePath}")
            Log.d(tag, "Successfully copied $copiedCount files to Downloads")
        } catch (e: Exception) {
            Log.e(tag, "Error copying files to Downloads", e)
            _uiState.value = FileScreenUiState.Error("Failed to download files: ${e.message}")
        }
    }

    private fun createShareIntent(files: List<File>) {
        try {
            val uris = files.mapNotNull { file ->
                try {
                    FileProvider.getUriForFile(
                        getApplication(),
                        "${getApplication<Application>().packageName}.fileprovider",
                        file
                    )
                } catch (e: Exception) {
                    Log.e(tag, "Failed to create URI for file: ${file.name}", e)
                    null
                }
            }

            if (uris.isEmpty()) {
                _uiState.value = FileScreenUiState.Error("No files available to share")
                return
            }

            val intent = Intent().apply {
                if (uris.size == 1) {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_STREAM, uris[0])
                } else {
                    action = Intent.ACTION_SEND_MULTIPLE
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                }
                type = "*/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            _shareIntent.value = Intent.createChooser(intent, "Share files")
            Log.d(tag, "Created share intent for ${uris.size} file(s)")
        } catch (e: Exception) {
            Log.e(tag, "Error creating share intent", e)
            _uiState.value = FileScreenUiState.Error("Failed to create share intent: ${e.message}")
        }
    }

    fun onShareIntentHandled() {
        _shareIntent.value = null
    }
}
