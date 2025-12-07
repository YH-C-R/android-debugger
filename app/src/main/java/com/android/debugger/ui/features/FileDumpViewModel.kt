package com.android.debugger.ui.features

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.Export
import com.android.debugger.develop.ExportResult
import com.android.debugger.develop.FileDump
import com.android.debugger.develop.FileInfo
import com.android.debugger.develop.HistoryKey
import com.android.debugger.develop.Item
import com.android.debugger.develop.WifiShareInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class FileContentState {
    object Initial : FileContentState()
    data class FileContent(val name: String, val content: String) : FileContentState()
    data class DirectoryListing(val name: String, val children: List<File>) : FileContentState()
    data class Error(val message: String) : FileContentState()
}

class FileDumpViewModel(application: Application) :
    BaseViewModel<FileContentState>(application, FileContentState.Initial),
    HistoryHandler {

    protected val tag = "FileDumpViewModel"
    private val fileDump = FileDump()
    private val export = Export()
    private var currentFileToExport: File? = null

    // HistoryHandler implementation - initialized in init block to access viewModelScope
    private val historyHandler: HistoryHandler = DefaultHistoryHandler(
        HistoryKey.HISTORY_FILE_DATA_STORE_KEY,
        getApplication(),
        viewModelScope
    )

    override val history: StateFlow<List<Item>>
        get() = historyHandler.history

    override fun onHistoryUpdate(update: HistoryUpdate) {
        historyHandler.onHistoryUpdate(update)
    }

    fun loadFile(filePath: String) {
        val fileInfo = fileDump.getFileInfo(filePath)

        when (fileInfo) {
            is FileInfo.Error -> updateContent(FileContentState.Error(fileInfo.error))
            is FileInfo.Success -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val file = fileInfo.file
                    currentFileToExport = file // Store for export

                    val newContent = when {
                        file.isFile -> {
                            val content = try {
                                file.readText()
                            } catch (e: Exception) {
                                "Error reading file content: ${e.message}"
                            }
                            FileContentState.FileContent(file.name, content)
                        }

                        file.isDirectory -> {
                            val children = file.listFiles()?.sorted()?.toList() ?: emptyList()
                            FileContentState.DirectoryListing(file.name, children)
                        }

                        else -> {
                            // This case should ideally not happen if file.exists() is true
                            FileContentState.Error("Unknown file type.")
                        }
                    }

                    // Add to history only after successful load
                    onHistoryUpdate(HistoryUpdate.Add(filePath))
                    updateContent(newContent)
                }
            }
        }
    }

    override fun onExport(exportAction: ExportAction) {
        when (exportAction) {
            is ExportAction.Request -> {
                val error =
                    _uiState.value.content is FileContentState.Error || currentFileToExport == null
                if (error) {
                    updateContent(FileContentState.Error("No file loaded to export"))
                }
                super.onExport(ExportAction.Request(exportAction.show && !error))
            }

            ExportAction.LocalDownload -> {
                super.onExport(exportAction) // Close dialog
                val file = currentFileToExport
                if (file != null) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val result = export.downLoadToLocal(file)
                        when (result) {
                            is ExportResult.Success -> updateContent(
                                FileContentState.Error("Downloaded: ${result.hint}")
                            )

                            is ExportResult.Error -> updateContent(
                                FileContentState.Error(result.error)
                            )
                        }
                    }
                } else {
                    updateContent(FileContentState.Error("No file selected for export"))
                }
            }

            ExportAction.SharedOtherDevice -> {
                super.onExport(exportAction) // Close dialog
                val file = currentFileToExport
                if (file != null) {
                    val shareInfo = export.shareByWifi(getApplication(), file)
                    when (shareInfo) {
                        is WifiShareInfo.Success -> {
                            // Update state with WiFi share info (shows QR code dialog)
                            updateWifiShareInfo(
                                WifiShareData(
                                    qrCode = shareInfo.qrCode,
                                    url = shareInfo.url,
                                    fileName = shareInfo.fileName,
                                    fileSize = shareInfo.fileSize
                                )
                            )
                        }
                        is WifiShareInfo.Error -> {
                            updateContent(FileContentState.Error(shareInfo.message))
                        }
                    }
                } else {
                    updateContent(FileContentState.Error("No file selected for export"))
                }
            }

            ExportAction.SharedCloud -> {
                super.onExport(exportAction) // Close dialog
                val file = currentFileToExport
                if (file != null) {
                    val result = export.shareByCould(getApplication(), file)
                    when (result) {
                        is ExportResult.Success -> updateContent(
                            FileContentState.Error("Cloud sharing: ${result.hint}")
                        )

                        is ExportResult.Error -> updateContent(
                            FileContentState.Error(result.error)
                        )
                    }
                } else {
                    updateContent(FileContentState.Error("No file selected for export"))
                }
            }
        }
    }

    /**
     * Stop WiFi sharing and close the QR code dialog
     */
    fun stopWifiSharing() {
        export.stopWifiSharing()
        updateWifiShareInfo(null)  // Clear WiFi share state (closes dialog)
    }
}
