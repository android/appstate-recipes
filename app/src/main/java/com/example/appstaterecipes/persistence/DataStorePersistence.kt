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

import androidx.appstate.datastore.PersistToDataStore
import androidx.appstate.datastore.syncToDataStore
import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer

// [START statestore_datastore_example]
@Serializable
enum class ReadingFontScale(val label: String) {
    SMALL("Small"),
    DEFAULT("Default"),
    LARGE("Large"),
}

object DarkThemeKey : StateStoreKey<Boolean>(defaultValue = false), PersistToDataStore<Boolean> {
    override val name = "dark_theme"
    override val serializer = Boolean.serializer()
}

object FontScaleKey :
    StateStoreKey<ReadingFontScale>(defaultValue = ReadingFontScale.DEFAULT),
    PersistToDataStore<ReadingFontScale> {
    override val name = "font_scale"
    override val serializer = ReadingFontScale.serializer()
}

suspend fun StateStore.syncReaderSettings(
    filePath: String,
    dataStoreScope: CoroutineScope,
) {
    // Prime persisted keys so syncToDataStore sees them in StateStore.keys at startup.
    getState(DarkThemeKey)
    getState(FontScaleKey)
    syncToDataStore(filePath, dataStoreScope)
}
// [END statestore_datastore_example]
