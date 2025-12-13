package com.android.debugger.ui.features

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.FileDump
import com.android.debugger.develop.FileInfo
import com.android.debugger.develop.HistoryKey
import com.android.debugger.develop.Item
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

    private val fileDump = FileDump()
    private var currentFileToExport: File? = null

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

    override fun getExportableFile(): File? = currentFileToExport

    override fun showError(message: String) {
        updateContent(FileContentState.Error(message))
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
                            FileContentState.Error("Unknown file type.")
                        }
                    }

                    onHistoryUpdate(HistoryUpdate.Add(filePath))
                    updateContent(newContent)
                }
            }
        }
    }

}
