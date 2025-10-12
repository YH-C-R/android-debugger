package com.android.debugger.ui.features

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.FileDump
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FileDumpViewModel : ViewModel() {

    private val fileDump = FileDump()

    // Backing property to hold the file content state
    private val _fileContent = MutableStateFlow<String?>("Enter a file path and click Run.")

    // Publicly exposed StateFlow for the UI to observe
    val fileContent: StateFlow<String?> = _fileContent.asStateFlow()

    /**
     * Loads the content of the file at the given path on a background thread.
     * Updates the fileContent StateFlow with the result.
     */
    fun loadFileInfo(filePath: String) {
        if (filePath.isBlank()) {
            _fileContent.value = "Error: File path cannot be empty."
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val success = fileDump.checkFileExist(filePath)
            if (success) {
                _fileContent.value = fileDump.getFiles()
            } else {
                _fileContent.value = "Error: Could not load file. Check path and permissions."
            }
        }
    }
}
