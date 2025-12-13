package com.android.debugger.ui.features

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.android.debugger.develop.Export
import com.android.debugger.develop.ExportResult
import com.android.debugger.develop.WifiShareInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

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

    // Shared export instance for all ViewModels
    protected val export = Export()

    /**
     * Child ViewModels must implement this to provide the file to export.
     * Return null if no file is available.
     */
    protected abstract fun getExportableFile(): File?

    /**
     * Child ViewModels can override this to show custom error messages.
     * Default shows generic error message.
     */
    protected abstract fun showError(message: String)

    /**
     * Common export functionality - handles all export actions
     */
    open fun onExport(exportAction: ExportAction) {
        when (exportAction) {
            is ExportAction.Request -> {
                val file = getExportableFile()
                val hasError = file == null
                if (hasError && exportAction.show) {
                    showError("No file loaded to export")
                }
                _uiState.value =
                    _uiState.value.copy(showExportDialog = exportAction.show && !hasError)
            }

            ExportAction.LocalDownload -> {
                _uiState.value = _uiState.value.copy(showExportDialog = false)
                val file = getExportableFile()
                if (file != null) {
                    viewModelScope.launch(Dispatchers.IO) {
                        when (val result = export.downLoadToLocal(file)) {
                            is ExportResult.Success -> showError("Downloaded: ${result.hint}")
                            is ExportResult.Error -> showError(result.error)
                        }
                    }
                } else {
                    showError("No file selected for export")
                }
            }

            ExportAction.SharedOtherDevice -> {
                _uiState.value = _uiState.value.copy(showExportDialog = false)
                val file = getExportableFile()
                if (file != null) {
                    when (val shareInfo = export.shareByWifi(getApplication(), file)) {
                        is WifiShareInfo.Success -> {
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
                            showError(shareInfo.message)
                        }
                    }
                } else {
                    showError("No file selected for export")
                }
            }

            ExportAction.SharedCloud -> {
                _uiState.value = _uiState.value.copy(showExportDialog = false)
                val file = getExportableFile()
                if (file != null) {
                    when (val result = export.shareByCould(getApplication(), file)) {
                        is ExportResult.Success -> showError("Cloud sharing: ${result.hint}")
                        is ExportResult.Error -> showError(result.error)
                    }
                } else {
                    showError("No file selected for export")
                }
            }
        }
    }

    fun stopWifiSharing() {
        export.stopWifiSharing()
        updateWifiShareInfo(null)
    }

    protected fun updateContent(content: T) {
        _uiState.value = _uiState.value.copy(content = content)
    }

    protected fun updateWifiShareInfo(wifiShareData: WifiShareData?) {
        _uiState.value = _uiState.value.copy(wifiShareInfo = wifiShareData)
    }
}
