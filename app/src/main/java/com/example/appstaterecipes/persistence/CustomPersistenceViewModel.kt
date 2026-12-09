/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.appstaterecipes.persistence

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.appstate.statestore.StateStore
import androidx.appstate.transform.transform
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DataStoreExampleUiState(
    val darkTheme: Boolean = false,
    val fontScale: ReadingFontScale = ReadingFontScale.DEFAULT,
    val restartCount: Int = 0,
)

data class CustomListenerExampleUiState(
    val compactLayout: Boolean = false,
    val savedCounter: Int = 0,
    val draftNote: String = "",
    val storedEntriesSummary: String = "(empty)",
    val restartCount: Int = 0,
)

class CustomPersistenceViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStoreFile = File(application.filesDir, "reader_settings_statestore.json")
    private val sharedPrefs: SharedPreferences = application.getSharedPreferences(
        "custom_listener_statestore_prefs",
        Context.MODE_PRIVATE,
    )
    private val sharedPrefsCustomPersistence = SharedPreferencesCustomPersistence(sharedPrefs)

    private var dataStoreStateStore by mutableStateOf(StateStore())
    private var dataStoreRestartCount by mutableIntStateOf(0)
    private var dataStoreSyncJob: Job? = null
    private var dataStoreIoScope: CoroutineScope? = null

    private var customStateStore by mutableStateOf(StateStore())
    private var customRestartCount by mutableIntStateOf(0)
    private var customSyncJob: Job? = null
    private var storedPrefsSummary by mutableStateOf(formatSharedPrefs(sharedPrefs))

    private val prefsChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ ->
            storedPrefsSummary = formatSharedPrefs(prefs)
        }

    val dataStoreUiState: State<DataStoreExampleUiState> = transform(
        initialValue = DataStoreExampleUiState(),
        scope = viewModelScope,
    ) {
        val store = dataStoreStateStore
        DataStoreExampleUiState(
            darkTheme = store.getState(DarkThemeKey).value,
            fontScale = store.getState(FontScaleKey).value,
            restartCount = dataStoreRestartCount,
        )
    }

    val customListenerUiState: State<CustomListenerExampleUiState> = transform(
        initialValue = CustomListenerExampleUiState(),
        scope = viewModelScope,
    ) {
        val store = customStateStore
        CustomListenerExampleUiState(
            compactLayout = store.getState(CompactLayoutKey).value,
            savedCounter = store.getState(SavedCounterKey).value,
            draftNote = store.getState(DraftNoteKey).value.orEmpty(),
            storedEntriesSummary = storedPrefsSummary,
            restartCount = customRestartCount,
        )
    }

    init {
        sharedPrefs.registerOnSharedPreferenceChangeListener(prefsChangeListener)
        startDataStoreSession(dataStoreStateStore)
        startCustomListenerSession(customStateStore)
    }

    fun setDarkTheme(enabled: Boolean) {
        dataStoreStateStore.setState(DarkThemeKey, enabled)
    }

    fun setFontScale(scale: ReadingFontScale) {
        dataStoreStateStore.setState(FontScaleKey, scale)
    }

    fun simulateDataStoreRestart() {
        viewModelScope.launch {
            stopDataStoreSession()
            val freshStore = StateStore()
            dataStoreStateStore = freshStore
            dataStoreRestartCount++
            startDataStoreSession(freshStore)
        }
    }

    fun clearDataStoreStorage() {
        viewModelScope.launch {
            stopDataStoreSession()
            withContext(Dispatchers.IO) {
                dataStoreFile.delete()
            }
            val freshStore = StateStore()
            dataStoreStateStore = freshStore
            startDataStoreSession(freshStore)
        }
    }

    fun setCompactLayout(compact: Boolean) {
        customStateStore.setState(CompactLayoutKey, compact)
    }

    fun incrementSavedCounter() {
        customStateStore.updateState(SavedCounterKey) { it + 1 }
    }

    fun decrementSavedCounter() {
        customStateStore.updateState(SavedCounterKey) { (it - 1).coerceAtLeast(0) }
    }

    fun setDraftNote(note: String) {
        customStateStore.setState(DraftNoteKey, note.takeIf { it.isNotEmpty() })
    }

    fun simulateCustomListenerRestart() {
        viewModelScope.launch {
            customSyncJob?.cancelAndJoin()
            val freshStore = StateStore()
            customStateStore = freshStore
            customRestartCount++
            startCustomListenerSession(freshStore)
        }
    }

    fun clearCustomListenerStorage() {
        viewModelScope.launch {
            customSyncJob?.cancelAndJoin()
            withContext(Dispatchers.IO) {
                sharedPrefs.edit { clear() }
            }
            storedPrefsSummary = formatSharedPrefs(sharedPrefs)
            val freshStore = StateStore()
            customStateStore = freshStore
            startCustomListenerSession(freshStore)
        }
    }

    private fun startDataStoreSession(store: StateStore) {
        val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        dataStoreIoScope = ioScope
        dataStoreSyncJob = viewModelScope.launch(Dispatchers.Main) {
            store.syncReaderSettings(
                filePath = dataStoreFile.absolutePath,
                dataStoreScope = ioScope,
            )
        }
    }

    private suspend fun stopDataStoreSession() {
        dataStoreSyncJob?.cancelAndJoin()
        dataStoreSyncJob = null
        dataStoreIoScope?.coroutineContext?.job?.cancelAndJoin()
        dataStoreIoScope = null
    }

    private fun startCustomListenerSession(store: StateStore) {
        store.getState(CompactLayoutKey)
        store.getState(SavedCounterKey)
        store.getState(DraftNoteKey)
        customSyncJob = viewModelScope.launch {
            store.syncToCustomPersistence(sharedPrefsCustomPersistence)
        }
    }

    override fun onCleared() {
        sharedPrefs.unregisterOnSharedPreferenceChangeListener(prefsChangeListener)
        dataStoreSyncJob?.cancel()
        dataStoreIoScope?.coroutineContext?.job?.cancel()
        customSyncJob?.cancel()
    }
}

private fun formatSharedPrefs(prefs: SharedPreferences): String {
    val entries = prefs.all.entries.sortedBy { it.key }
    if (entries.isEmpty()) return "(empty)"
    return entries.joinToString(separator = "\n") { (key, value) ->
        val formatted = if (value is String) "\"$value\"" else value.toString()
        "$key = $formatted"
    }
}
