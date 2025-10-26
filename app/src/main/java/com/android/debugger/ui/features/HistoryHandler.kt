package com.android.debugger.ui.features

import android.app.Application
import com.android.debugger.develop.HistoryData
import com.android.debugger.develop.Item
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Defines a contract for classes that can provide and manage history.
 * This allows us to inject history functionality into any ViewModel that needs it.
 */
interface HistoryHandler {
    val history: StateFlow<List<Item>>
    fun onHistoryUpdate(update: HistoryUpdate)
}

sealed class HistoryUpdate {
    data class Add(val value: String) : HistoryUpdate()
    data class Remove(val value: String) : HistoryUpdate()
    data class Favorite(val value: String) : HistoryUpdate()
}

/**
 * The default implementation of HistoryHandler.
 * It encapsulates all the logic for interacting with HistoryData.
 */
class DefaultHistoryHandler(
    key: String,
    application: Application,
    private val scope: CoroutineScope
) : HistoryHandler {
    private val historyData = HistoryData(
        application,
        key = key
    )

    override val history: StateFlow<List<Item>> = historyData.historyFlow
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    override fun onHistoryUpdate(update: HistoryUpdate) {
        scope.launch {
            when (update) {
                is HistoryUpdate.Add -> historyData.addToHistory(update.value)
                is HistoryUpdate.Remove -> historyData.removeFromHistory(update.value)
                is HistoryUpdate.Favorite -> historyData.toggleFavorite(update.value)
            }
        }
    }
}
