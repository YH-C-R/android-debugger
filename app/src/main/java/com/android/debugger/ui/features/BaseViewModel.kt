package com.android.debugger.ui.features

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class ExportAction {
    data class Request(val show: Boolean) : ExportAction()
    object LocalDownload : ExportAction()
    object SharedOtherDevice : ExportAction()
    object SharedCloud : ExportAction()
}

/**
 * Generic BaseViewModel that provides common functionality for all pages.
 * Each page specifies its own content type T.
 *
 * @param T The type of content state for the specific page
 * @param application The application context
 * @param initialContent The initial content state for the page
 */
abstract class BaseViewModel<T>(
    application: Application,
    initialContent: T
) : AndroidViewModel(application) {
    // Common state management for all pages
    protected val _uiState = MutableStateFlow(PageUiState(content = initialContent))
    val uiState: StateFlow<PageUiState<T>> = _uiState.asStateFlow()

    // Common export functionality - child classes override to add file handling
    open fun onExport(exportAction: ExportAction) {
        when (exportAction) {
            is ExportAction.Request -> {
                _uiState.value = _uiState.value.copy(showExportDialog = exportAction.show)
            }

            else -> {
                // Child ViewModels handle actual export with file
                _uiState.value = _uiState.value.copy(showExportDialog = false)
            }
        }
    }

    // Helper methods to avoid state mutation duplication
    protected fun updateContent(content: T) {
        _uiState.value = _uiState.value.copy(content = content)
    }

    protected fun updateWifiShareInfo(wifiShareData: WifiShareData?) {
        _uiState.value = _uiState.value.copy(wifiShareInfo = wifiShareData)
    }
}
