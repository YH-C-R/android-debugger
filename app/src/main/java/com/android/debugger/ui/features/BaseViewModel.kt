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
 * BaseViewModel now only contains logic that is truly common to ALL ViewModels.
 * The history logic has been moved to HistoryHandler.kt.
 */
open class BaseViewModel(application: Application) : AndroidViewModel(application) {

    protected val _showExportDialog = MutableStateFlow(false)
    val showExportDialog: StateFlow<Boolean> = _showExportDialog.asStateFlow()

    protected val _shareIntent = MutableStateFlow<Intent?>(null)
    val shareIntent: StateFlow<Intent?> = _shareIntent.asStateFlow()

    public open fun onExport(exportAction: Export) {
        when (exportAction) {
            is Export.Request -> _showExportDialog.value = exportAction.show
            else -> {
                _showExportDialog.value = false
            }
        }
    }
}
