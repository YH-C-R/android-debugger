package com.android.debugger.ui.features

import android.app.Application
import android.content.Intent
import android.os.Environment
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.ExportResult
import com.android.debugger.develop.FileDump
import com.android.debugger.develop.FileInfo
import com.android.debugger.develop.HISTORY_KEY
import com.android.debugger.develop.Item
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class FileScreenUiState {
    object Initial : FileScreenUiState()
    data class FileContent(val name: String, val content: String) : FileScreenUiState()
    data class DirectoryListing(val name: String, val children: List<File>) : FileScreenUiState()
    data class Error(val message: String) : FileScreenUiState()
}

class FileDumpViewModel(application: Application) : BaseViewModel(application), HistoryHandler {

    private val tag = "FileDumpViewModel"
    private val fileDump = FileDump()
    private val _uiState = MutableStateFlow<FileScreenUiState>(FileScreenUiState.Initial)
    val uiState: StateFlow<FileScreenUiState> = _uiState.asStateFlow()
    private var currentFileToExport: File? = null

    // HistoryHandler implementation - initialized in init block to access viewModelScope
    private val historyHandler: HistoryHandler = DefaultHistoryHandler(
        HISTORY_KEY.HISTORY_FILE_DATA_STORE_KEY,
        getApplication(),
        viewModelScope
    )

    // Expose HistoryHandler interface methods
    override val history: StateFlow<List<Item>>
        get() = historyHandler.history

    override fun onHistoryUpdate(update: HistoryUpdate) {
        historyHandler.onHistoryUpdate(update)
    }

    fun loadFile(filePath: String) {
        val fileInfo = fileDump.getFileInfo(filePath)

        when (fileInfo) {
            is FileInfo.Error -> _uiState.value = FileScreenUiState.Error(fileInfo.error)
            is FileInfo.Success -> {
                viewModelScope.launch(Dispatchers.IO) {
                    // Add the path to history
                    onHistoryUpdate(HistoryUpdate.Add(filePath))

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

    override fun onExport(exportAction: Export) {
        when (exportAction) {
            is Export.LocalDownload -> {
                super.onExport(exportAction)
                downloadToLocal()
            }

            is Export.SharedDownload -> {
                super.onExport(exportAction)
                shareToOtherDevice()
            }

            is Export.Request -> {
                val error = _uiState.value is FileScreenUiState.Error
                if (error) {
                    _uiState.value = FileScreenUiState.Error("No file loaded to export")
                }
                super.onExport(Export.Request(!error))
            }
        }
    }

    private fun downloadToLocal() {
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

    private fun shareToOtherDevice() {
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
