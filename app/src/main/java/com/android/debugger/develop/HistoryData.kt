package com.android.debugger.develop

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.debugger.develop.HISTORY_KEY.HISTORY_CMD_STORE_KEY
import com.android.debugger.develop.HISTORY_KEY.HISTORY_FILE_DATA_STORE_KEY
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "history")

@Serializable
data class Item(val record: String, val isFavorite: Boolean = false)

data object HISTORY_KEY {
    const val HISTORY_FILE_DATA_STORE_KEY = "path_history_list_json"
    const val HISTORY_CMD_STORE_KEY = "cmd_history_list_json"
}

const val MAX_HISTORY_SIZE = 30;

class HistoryData(private val context: Context) {

    private val fileHistoryKey = stringPreferencesKey(HISTORY_FILE_DATA_STORE_KEY)
    private val cmdHistoryKey = stringPreferencesKey(HISTORY_CMD_STORE_KEY)

    val fileHistoryFlow: Flow<List<Item>> = context.dataStore.data.map { preferences ->
        getHistoryFromPreference(preferences, fileHistoryKey)
    }

    val cmdHistoryFlow: Flow<List<Item>> = context.dataStore.data.map { preferences ->
        getHistoryFromPreference(preferences, cmdHistoryKey)
    }

    suspend fun getHistory(key: String): List<Item> {
        return when (key) {
            HISTORY_FILE_DATA_STORE_KEY -> fileHistoryFlow.first()
            HISTORY_CMD_STORE_KEY -> cmdHistoryFlow.first()
            else -> emptyList()
        }
    }

    suspend fun addToHistory(key: String, itemName: String) {
        val dataKey = when (key) {
            HISTORY_FILE_DATA_STORE_KEY -> fileHistoryKey
            HISTORY_CMD_STORE_KEY -> cmdHistoryKey
            else -> return
        }
        context.dataStore.edit { settings ->
            val jsonString = settings[dataKey] ?: "[]"
            val currentHistory = try {
                Json.decodeFromString<List<Item>>(jsonString).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            if (currentHistory.size == MAX_HISTORY_SIZE) {
                currentHistory.removeAt(MAX_HISTORY_SIZE - 1);
            }
            currentHistory.removeAll { it.record == itemName }
            currentHistory.add(0, Item(record = itemName, isFavorite = false))

            settings[dataKey] = Json.encodeToString(currentHistory)
        }
    }

    suspend fun toggleFavorite(key: String, itemName: String) {
        val dataKey = when (key) {
            HISTORY_FILE_DATA_STORE_KEY -> fileHistoryKey
            HISTORY_CMD_STORE_KEY -> cmdHistoryKey
            else -> return
        }
        context.dataStore.edit { settings ->
            val jsonString = settings[dataKey] ?: ""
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

            settings[dataKey] = Json.encodeToString(currentHistory)
        }
    }

    suspend fun removeFromHistory(key: String, itemName: String) {
        val dataKey = when (key) {
            HISTORY_FILE_DATA_STORE_KEY -> fileHistoryKey
            HISTORY_CMD_STORE_KEY -> cmdHistoryKey
            else -> return
        }
        context.dataStore.edit { settings ->
            val jsonString = settings[dataKey] ?: ""
            if (jsonString.isEmpty()) {
                return@edit
            }
            val currentHistory = try {
                Json.decodeFromString<List<Item>>(jsonString).toMutableList()
            } catch (e: Exception) {
                return@edit // Exit if data is corrupted
            }

            currentHistory.removeAll { it.record == itemName }
            settings[dataKey] = Json.encodeToString(currentHistory)
        }
    }

    private fun getHistoryFromPreference(
        preferences: Preferences,
        key: Preferences.Key<String>
    ): List<Item> {
        // Read the JSON string from DataStore. If it doesn't exist, use an empty list representation.
        val jsonString = preferences[key] ?: "[]"
        // Decode the JSON string back into a List of HistoryItem objects.
        return try {
            Json.decodeFromString<List<Item>>(jsonString).sortedByDescending { it.isFavorite }
        } catch (e: Exception) {
            // If decoding fails (e.g., corrupted data), return an empty list.
            emptyList()
        }
    }
}
