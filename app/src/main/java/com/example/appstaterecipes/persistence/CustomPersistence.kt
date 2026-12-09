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

import android.content.SharedPreferences
import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import androidx.appstate.transform.listener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// [START custom_statestore_persistence]
/**
 * Result of looking up a [StateStoreKey] in a custom backing store.
 *
 * Distinguishing [Absent] from `Found(null)` lets [syncToCustomPersistence] keep
 * [StateStoreKey.defaultValue] when nothing has been saved yet while still restoring explicit
 * `null` values for nullable keys.
 */
sealed interface CustomPersistenceLookup<out T> {
    data object Absent : CustomPersistenceLookup<Nothing>
    data class Found<T>(val value: T) : CustomPersistenceLookup<T>
}

/**
 * Pluggable contract for syncing [StateStore] keys to a custom key-value backend (such as
 * [SharedPreferences], SQLite, encrypted storage, or a multiplatform settings store) without
 * depending on `DataStore` or `kotlinx.serialization` JSON.
 */
interface StateStoreCustomPersistence {
    fun shouldPersist(key: StateStoreKey<*>): Boolean
    suspend fun <T> restore(key: StateStoreKey<T>): CustomPersistenceLookup<T>
    suspend fun <T> save(key: StateStoreKey<T>, value: T)
}

private object Uninitialized

/**
 * Synchronizes matching keys in this [StateStore] with [customPersistence] using [listener].
 *
 * Built entirely on public AppState APIs ([listener], [StateStore.keys], [StateStore.getState],
 * and [StateStore.setState]), this runs until the calling coroutine is cancelled.
 */
suspend fun StateStore.syncToCustomPersistence(
    customPersistence: StateStoreCustomPersistence,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    listener(dispatcher = dispatcher) {
        for (stateKey in keys) {
            if (customPersistence.shouldPersist(stateKey)) {
                key(stateKey) {
                    SyncCustomKeyEffect(
                        stateKey = stateKey,
                        customPersistence = customPersistence,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> StateStore.SyncCustomKeyEffect(
    stateKey: StateStoreKey<T>,
    customPersistence: StateStoreCustomPersistence,
) {
    var isRestored by remember { mutableStateOf(false) }
    val lastPersisted = remember { mutableStateOf<Any?>(Uninitialized) }
    val currentValue = getState(stateKey).value

    LaunchedEffect(stateKey) {
        when (val lookup = customPersistence.restore(stateKey)) {
            is CustomPersistenceLookup.Found -> {
                lastPersisted.value = lookup.value
                setState(stateKey, lookup.value)
            }
            CustomPersistenceLookup.Absent -> {
                lastPersisted.value = stateKey.defaultValue
            }
        }
        isRestored = true
    }

    if (isRestored) {
        LaunchedEffect(stateKey, currentValue) {
            if (currentValue != lastPersisted.value) {
                customPersistence.save(stateKey, currentValue)
                lastPersisted.value = currentValue
            }
        }
    }
}
// [END custom_statestore_persistence]

// [START shared_preferences_persistence]
interface CustomPersistenceKey {
    val storageKey: String
}

class SharedPreferencesCustomPersistence(
    private val prefs: SharedPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : StateStoreCustomPersistence {

    override fun shouldPersist(key: StateStoreKey<*>): Boolean = key is CustomPersistenceKey

    override suspend fun <T> restore(key: StateStoreKey<T>): CustomPersistenceLookup<T> {
        val customKey = key as? CustomPersistenceKey ?: return CustomPersistenceLookup.Absent
        return withContext(ioDispatcher) {
            if (!prefs.contains(customKey.storageKey)) {
                CustomPersistenceLookup.Absent
            } else {
                @Suppress("UNCHECKED_CAST")
                CustomPersistenceLookup.Found(prefs.all[customKey.storageKey] as T)
            }
        }
    }

    override suspend fun <T> save(key: StateStoreKey<T>, value: T) {
        val customKey = key as? CustomPersistenceKey ?: return
        withContext(ioDispatcher) {
            prefs.edit {
                when (value) {
                    null -> remove(customKey.storageKey)
                    is Boolean -> putBoolean(customKey.storageKey, value)
                    is Int -> putInt(customKey.storageKey, value)
                    is Long -> putLong(customKey.storageKey, value)
                    is Float -> putFloat(customKey.storageKey, value)
                    is String -> putString(customKey.storageKey, value)
                    is Set<*> -> {
                        @Suppress("UNCHECKED_CAST")
                        putStringSet(customKey.storageKey, value as Set<String>)
                    }
                    else -> error("Unsupported SharedPreferences type: ${value::class}")
                }
            }
        }
    }
}

object CompactLayoutKey :
    StateStoreKey<Boolean>(defaultValue = false),
    CustomPersistenceKey {
    override val storageKey: String = "compact_layout"
}

object SavedCounterKey :
    StateStoreKey<Int>(defaultValue = 0),
    CustomPersistenceKey {
    override val storageKey: String = "saved_counter"
}

object DraftNoteKey :
    StateStoreKey<String?>(defaultValue = null),
    CustomPersistenceKey {
    override val storageKey: String = "draft_note"
}
// [END shared_preferences_persistence]
