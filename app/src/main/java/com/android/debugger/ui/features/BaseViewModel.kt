package com.android.debugger.ui.features

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class Export {
    data class Request(val show: Boolean) : Export()
    data class LocalDownload(val reason: String) : Export()
    data class SharedDownload(val reason: String) : Export()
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

    // Common export functionality - no duplication across pages!
    open fun onExport(exportAction: Export) {
        when (exportAction) {
            is Export.Request -> {
                _uiState.value = _uiState.value.copy(showExportDialog = exportAction.show)
            }

            else -> {
                _uiState.value = _uiState.value.copy(showExportDialog = false)
            }
        }
    }

    // Helper methods to avoid state mutation duplication
    protected fun updateContent(content: T) {
        _uiState.value = _uiState.value.copy(content = content)
    }

    protected fun updateShareIntent(intent: Intent?) {
        _uiState.value = _uiState.value.copy(shareIntent = intent)
    }

    protected fun updateShowExportDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showExportDialog = show)
    }
}
