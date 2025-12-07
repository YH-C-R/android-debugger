package com.android.debugger.ui.features

import android.content.Intent
import android.graphics.Bitmap

/**
 * Generic UI state wrapper for all pages.
 * Each page can define its own content type T.
 *
 * Example usage:
 *   FileDumpViewModel: PageUiState<FileContentState>
 *   CommandViewModel: PageUiState<CommandState>
 */
data class PageUiState<T>(
    val content: T,
    val showExportDialog: Boolean = false,
    val shareIntent: Intent? = null,
    val wifiShareInfo: WifiShareData? = null
)

/**
 * WiFi sharing state data
 */
data class WifiShareData(
    val qrCode: Bitmap,
    val url: String,
    val fileName: String,
    val fileSize: Long
)