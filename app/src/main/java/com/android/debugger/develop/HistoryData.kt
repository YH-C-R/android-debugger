package com.android.debugger.develop

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "history")

@Serializable
data class Item(val record: String, val isFavorite: Boolean = false)

class HistoryData(private val context: Context) {

    private val historyKey = stringPreferencesKey("path_history_list_json")

    val historyFlow: Flow<List<Item>> = context.dataStore.data.map { preferences ->
        // Read the JSON string from DataStore. If it doesn't exist, use an empty list representation.
        val jsonString = preferences[historyKey] ?: "[]"
        // Decode the JSON string back into a List of HistoryItem objects.
        try {
            Json.decodeFromString<List<Item>>(jsonString)
        } catch (e: Exception) {
            // If decoding fails (e.g., corrupted data), return an empty list.
            emptyList()
        }
    }

    suspend fun getHistory(): List<Item> {
        return historyFlow.first();
    }

    suspend fun addPathToHistory(newPath: String) {
        context.dataStore.edit { settings ->
            val jsonString = settings[historyKey] ?: "[]"
            val currentHistory = try {
                Json.decodeFromString<List<Item>>(jsonString).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }

            currentHistory.removeAll { it.record == newPath }
            currentHistory.add(0, Item(record = newPath, isFavorite = false))

            settings[historyKey] = Json.encodeToString(currentHistory)
        }
    }

    suspend fun toggleFavorite(itemName: String) {
        context.dataStore.edit { settings ->
            val jsonString = settings[historyKey] ?: ""
            if (jsonString.isEmpty()) {
                return@edit
            }
            val currentHistory = try {
                Json.decodeFromString<List<Item>>(jsonString).toMutableList()
            } catch (e: Exception) {
                return@edit
            }

            val itemIndex = currentHistory.indexOfFirst { it.record == itemName }
            if (itemIndex != -1) {
                val oldItem = currentHistory[itemIndex]
                currentHistory[itemIndex] = oldItem.copy(isFavorite = !oldItem.isFavorite)
            }

            settings[historyKey] = Json.encodeToString(currentHistory)
        }
    }

    suspend fun removeFromHistory(path: String) {
        context.dataStore.edit { settings ->
            val jsonString = settings[historyKey] ?: ""
            if (jsonString.isEmpty()) {
                return@edit
            }
            val currentHistory = try {
                Json.decodeFromString<List<Item>>(jsonString).toMutableList()
            } catch (e: Exception) {
                return@edit // Exit if data is corrupted
            }

            currentHistory.removeAll { it.record == path }
            settings[historyKey] = Json.encodeToString(currentHistory)
        }
    }
}
