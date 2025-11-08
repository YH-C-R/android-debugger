package com.android.debugger.ui.features

import android.content.Intent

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
    val shareIntent: Intent? = null
)