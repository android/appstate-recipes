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
import androidx.appstate.transform.testing.transformTest
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CustomPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun dataStorePersistence_savesAndRestoresKeys() = runBlocking {
        val storeFile = tempFolder.newFile("reader_settings.json").apply { delete() }

        val firstStore = StateStore()
        val firstIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val firstSyncJob = launch(Dispatchers.Default) {
            firstStore.syncReaderSettings(storeFile.absolutePath, firstIoScope)
        }

        kotlinx.coroutines.delay(100L)
        Snapshot.sendApplyNotifications()

        firstStore.setState(DarkThemeKey, true)
        firstStore.setState(FontScaleKey, ReadingFontScale.LARGE)
        Snapshot.sendApplyNotifications()

        withTimeout(5_000L) {
            while (
                !storeFile.exists() ||
                !storeFile.readText().let { json -> json.contains("true") && json.contains("LARGE") }
            ) {
                Snapshot.sendApplyNotifications()
                kotlinx.coroutines.delay(20L)
            }
        }

        firstSyncJob.cancelAndJoin()
        firstIoScope.coroutineContext.job.cancelAndJoin()

        val restoredStore = StateStore()
        val secondIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val secondSyncJob = launch(Dispatchers.Default) {
            restoredStore.syncReaderSettings(storeFile.absolutePath, secondIoScope)
        }

        withTimeout(5_000L) {
            while (
                !restoredStore.getState(DarkThemeKey).value ||
                restoredStore.getState(FontScaleKey).value != ReadingFontScale.LARGE
            ) {
                Snapshot.sendApplyNotifications()
                kotlinx.coroutines.delay(20L)
            }
        }

        assertTrue(restoredStore.getState(DarkThemeKey).value)
        assertEquals(ReadingFontScale.LARGE, restoredStore.getState(FontScaleKey).value)

        secondSyncJob.cancelAndJoin()
        secondIoScope.coroutineContext.job.cancelAndJoin()
    }

    @Test
    fun syncToCustomPersistence_restoresWithoutOverwritingOrEchoingBackToStorage() = transformTest {
        val backingMap = mutableMapOf<String, Any?>(
            "compact_layout" to true,
            "saved_counter" to 7,
            "draft_note" to "Initial draft",
        )
        val customPersistence = FakeKeyValueCustomPersistence(backingMap)
        val store = StateStore().apply { primeCustomKeys() }

        backgroundScope.launch {
            store.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()

        assertTrue(store.getState(CompactLayoutKey).value)
        assertEquals(7, store.getState(SavedCounterKey).value)
        assertEquals("Initial draft", store.getState(DraftNoteKey).value)
        // Restoring from storage must not trigger redundant save calls.
        assertEquals(0, customPersistence.saveCount)
    }

    @Test
    fun syncToCustomPersistence_persistsAndRestoresMutations() = transformTest {
        val backingMap = mutableMapOf<String, Any?>()
        val customPersistence = FakeKeyValueCustomPersistence(backingMap)

        val firstStore = StateStore().apply { primeCustomKeys() }
        val firstSync = backgroundScope.launch {
            firstStore.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()

        firstStore.setState(CompactLayoutKey, true)
        firstStore.updateState(SavedCounterKey) { it + 1 }
        firstStore.updateState(SavedCounterKey) { it + 1 }
        firstStore.setState(DraftNoteKey, "Ship recipe")
        advance()
        advance()

        assertEquals(true, backingMap["compact_layout"])
        assertEquals(2, backingMap["saved_counter"])
        assertEquals("Ship recipe", backingMap["draft_note"])
        assertEquals(3, backingMap.size)

        firstSync.cancel()
        advance()

        val secondStore = StateStore().apply { primeCustomKeys() }
        backgroundScope.launch {
            secondStore.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()

        assertTrue(secondStore.getState(CompactLayoutKey).value)
        assertEquals(2, secondStore.getState(SavedCounterKey).value)
        assertEquals("Ship recipe", secondStore.getState(DraftNoteKey).value)
    }

    @Test
    fun syncToCustomPersistence_clearingNullableKeyPersistsNull() = transformTest {
        val backingMap = mutableMapOf<String, Any?>("draft_note" to "Pending note")
        val customPersistence = FakeKeyValueCustomPersistence(backingMap)

        val store = StateStore().apply { primeCustomKeys() }
        backgroundScope.launch {
            store.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()
        assertEquals("Pending note", store.getState(DraftNoteKey).value)

        store.setState(DraftNoteKey, null)
        advance()
        advance()

        assertNull(store.getState(DraftNoteKey).value)
        assertTrue(backingMap.containsKey("draft_note"))
        assertNull(backingMap["draft_note"])
    }

    @Test
    fun syncToCustomPersistence_waitsForAsyncRestoreBeforeSavingDefaults() = transformTest {
        val restoreGate = CompletableDeferred<CustomPersistenceLookup<Int>>()
        val savedValues = mutableListOf<Any?>()
        val customPersistence = object : StateStoreCustomPersistence {
            override fun shouldPersist(key: StateStoreKey<*>): Boolean = key === SlowCounterKey

            @Suppress("UNCHECKED_CAST")
            override suspend fun <T> restore(key: StateStoreKey<T>): CustomPersistenceLookup<T> {
                return restoreGate.await() as CustomPersistenceLookup<T>
            }

            override suspend fun <T> save(key: StateStoreKey<T>, value: T) {
                savedValues.add(value)
            }
        }

        val stateStore = StateStore()
        stateStore.getState(SlowCounterKey)

        backgroundScope.launch {
            stateStore.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        // Restore is still suspended; default 0 must not be written to storage.
        assertTrue(savedValues.isEmpty())

        restoreGate.complete(CustomPersistenceLookup.Found(42))
        advance()
        advance()

        assertEquals(42, stateStore.getState(SlowCounterKey).value)
        assertTrue(savedValues.isEmpty())
    }

    @Test
    fun syncToCustomPersistence_stoppingKeyPersistenceDoesNotDisruptSiblingKeys() = transformTest {
        val backingMap = mutableMapOf<String, Any?>(
            "dynamic_setting" to "initial_dynamic",
            "stable_setting" to "kept",
        )
        val persistDynamic = mutableStateOf(true)
        val delegate = FakeKeyValueCustomPersistence(backingMap)
        val customPersistence = object : StateStoreCustomPersistence by delegate {
            override fun shouldPersist(key: StateStoreKey<*>): Boolean =
                when (key) {
                    DynamicSettingKey -> persistDynamic.value
                    else -> delegate.shouldPersist(key)
                }
        }
        val store = StateStore().apply {
            getState(DynamicSettingKey)
            getState(StableSettingKey)
        }

        backgroundScope.launch {
            store.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()

        assertEquals("initial_dynamic", store.getState(DynamicSettingKey).value)
        assertEquals("kept", store.getState(StableSettingKey).value)
        assertEquals(2, delegate.restoreCount)
        assertEquals(0, delegate.saveCount)

        // Stopping persistence for one key (or adding an unpersisted key) recomposes listener
        // without tearing down sibling keys' SyncCustomKeyEffect compositions.
        persistDynamic.value = false
        store.getState(SlowCounterKey)
        store.setState(StableSettingKey, "updated")
        advance()
        advance()

        assertEquals(2, delegate.restoreCount)
        assertEquals(1, delegate.saveCount)
        assertEquals("updated", backingMap["stable_setting"])
    }

    @Test
    fun sharedPreferencesCustomPersistence_roundTripsTypedValuesAndRemovesNull() = transformTest {
        val fakePrefs = InMemorySharedPreferences()
        val customPersistence = SharedPreferencesCustomPersistence(
            prefs = fakePrefs,
            ioDispatcher = testDispatcher,
        )

        val firstStore = StateStore().apply { primeCustomKeys() }
        val syncJob = backgroundScope.launch {
            firstStore.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()

        firstStore.setState(CompactLayoutKey, true)
        firstStore.updateState(SavedCounterKey) { it + 1 }
        firstStore.setState(DraftNoteKey, "Stored in SharedPreferences")
        advance()
        advance()

        assertEquals(true, fakePrefs.all["compact_layout"])
        assertEquals(1, fakePrefs.all["saved_counter"])
        assertEquals("Stored in SharedPreferences", fakePrefs.all["draft_note"])

        // Clearing nullable draft removes the key from SharedPreferences.
        firstStore.setState(DraftNoteKey, null)
        advance()
        advance()
        assertFalse(fakePrefs.contains("draft_note"))

        syncJob.cancel()
        advance()

        val restoredStore = StateStore().apply { primeCustomKeys() }
        backgroundScope.launch {
            restoredStore.syncToCustomPersistence(
                customPersistence = customPersistence,
                dispatcher = testDispatcher,
            )
        }
        advance()
        advance()

        assertTrue(restoredStore.getState(CompactLayoutKey).value)
        assertEquals(1, restoredStore.getState(SavedCounterKey).value)
        assertNull(restoredStore.getState(DraftNoteKey).value)
    }
}

private fun StateStore.primeCustomKeys() {
    getState(CompactLayoutKey)
    getState(SavedCounterKey)
    getState(DraftNoteKey)
}

private object SlowCounterKey : StateStoreKey<Int>(defaultValue = 0)

private object DynamicSettingKey :
    StateStoreKey<String>(defaultValue = ""),
    CustomPersistenceKey {
    override val storageKey: String = "dynamic_setting"
}

private object StableSettingKey :
    StateStoreKey<String>(defaultValue = ""),
    CustomPersistenceKey {
    override val storageKey: String = "stable_setting"
}

private class FakeKeyValueCustomPersistence(
    private val map: MutableMap<String, Any?>,
) : StateStoreCustomPersistence {
    var restoreCount: Int = 0
        private set
    var saveCount: Int = 0
        private set

    override fun shouldPersist(key: StateStoreKey<*>): Boolean = key is CustomPersistenceKey

    override suspend fun <T> restore(key: StateStoreKey<T>): CustomPersistenceLookup<T> {
        val customKey = key as? CustomPersistenceKey ?: return CustomPersistenceLookup.Absent
        restoreCount++
        return if (!map.containsKey(customKey.storageKey)) {
            CustomPersistenceLookup.Absent
        } else {
            @Suppress("UNCHECKED_CAST")
            CustomPersistenceLookup.Found(map[customKey.storageKey] as T)
        }
    }

    override suspend fun <T> save(key: StateStoreKey<T>, value: T) {
        val customKey = key as? CustomPersistenceKey ?: return
        saveCount++
        map[customKey.storageKey] = value
    }
}

private class InMemorySharedPreferences : SharedPreferences {
    private val data = ConcurrentHashMap<String, Any>()

    override fun getAll(): MutableMap<String, *> = HashMap(data)
    override fun getString(key: String?, defValue: String?): String? =
        data[key] as? String ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (data[key] as? Set<String>)?.toMutableSet() ?: defValues

    override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
        data[key] as? Boolean ?: defValue

    override fun contains(key: String?): Boolean = key != null && data.containsKey(key)

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val staged = LinkedHashMap<String, Any?>()
        private var clearAll = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor = apply {
            staged[key] = value
        }

        override fun putStringSet(
            key: String,
            values: MutableSet<String>?,
        ): SharedPreferences.Editor = apply {
            staged[key] = values?.toSet()
        }

        override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply {
            staged[key] = value
        }

        override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply {
            staged[key] = value
        }

        override fun putFloat(key: String, value: Float): SharedPreferences.Editor = apply {
            staged[key] = value
        }

        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply {
            staged[key] = value
        }

        override fun remove(key: String): SharedPreferences.Editor = apply {
            staged[key] = null
        }

        override fun clear(): SharedPreferences.Editor = apply {
            clearAll = true
        }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearAll) data.clear()
            for ((k, v) in staged) {
                if (v == null) data.remove(k) else data[k] = v
            }
        }
    }

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit
}
