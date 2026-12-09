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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.appstaterecipes.ui.excludeBottom
import com.example.appstaterecipes.ui.onlyBottom
import com.example.appstaterecipes.ui.plus
import com.example.appstaterecipes.ui.theme.AppStateRecipesTheme

@Composable
fun PersistenceScreen(viewModel: CustomPersistenceViewModel) {
    val dataStoreState by viewModel.dataStoreUiState
    val customState by viewModel.customListenerUiState

    PersistenceScreenContent(
        dataStoreState = dataStoreState,
        onDarkThemeChange = viewModel::setDarkTheme,
        onFontScaleChange = viewModel::setFontScale,
        onSimulateDataStoreRestart = viewModel::simulateDataStoreRestart,
        onClearDataStore = viewModel::clearDataStoreStorage,
        customState = customState,
        onCompactLayoutChange = viewModel::setCompactLayout,
        onIncrementSavedCounter = viewModel::incrementSavedCounter,
        onDecrementSavedCounter = viewModel::decrementSavedCounter,
        onDraftNoteChange = viewModel::setDraftNote,
        onSimulateCustomRestart = viewModel::simulateCustomListenerRestart,
        onClearCustomStorage = viewModel::clearCustomListenerStorage,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersistenceScreenContent(
    dataStoreState: DataStoreExampleUiState,
    onDarkThemeChange: (Boolean) -> Unit,
    onFontScaleChange: (ReadingFontScale) -> Unit,
    onSimulateDataStoreRestart: () -> Unit,
    onClearDataStore: () -> Unit,
    customState: CustomListenerExampleUiState,
    onCompactLayoutChange: (Boolean) -> Unit,
    onIncrementSavedCounter: () -> Unit,
    onDecrementSavedCounter: () -> Unit,
    onDraftNoteChange: (String) -> Unit,
    onSimulateCustomRestart: () -> Unit,
    onClearCustomStorage: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("StateStore Persistence") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.excludeBottom())
                .imePadding(),
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("statestore-datastore") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Custom listener") },
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp) + innerPadding.onlyBottom(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (selectedTab == 0) {
                    item {
                        DataStoreExampleCard(
                            state = dataStoreState,
                            onDarkThemeChange = onDarkThemeChange,
                            onFontScaleChange = onFontScaleChange,
                            onSimulateRestart = onSimulateDataStoreRestart,
                            onClearStorage = onClearDataStore,
                        )
                    }
                } else {
                    item {
                        CustomListenerExampleCard(
                            state = customState,
                            onCompactLayoutChange = onCompactLayoutChange,
                            onIncrementSavedCounter = onIncrementSavedCounter,
                            onDecrementSavedCounter = onDecrementSavedCounter,
                            onDraftNoteChange = onDraftNoteChange,
                            onSimulateRestart = onSimulateCustomRestart,
                            onClearStorage = onClearCustomStorage,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DataStoreExampleCard(
    state: DataStoreExampleUiState,
    onDarkThemeChange: (Boolean) -> Unit,
    onFontScaleChange: (ReadingFontScale) -> Unit,
    onSimulateRestart: () -> Unit,
    onClearStorage: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Out-of-the-box persistence using PersistToDataStore and StateStore.syncToDataStore.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Persisted Keys (PersistToDataStore)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reader dark theme")
                    Switch(
                        checked = state.darkTheme,
                        onCheckedChange = onDarkThemeChange,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Font scale")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadingFontScale.entries.forEach { scale ->
                            FilterChip(
                                selected = state.fontScale == scale,
                                onClick = { onFontScaleChange(scale) },
                                label = { Text(scale.label) },
                            )
                        }
                    }
                }
            }
        }

        RestartControlsRow(
            restartCount = state.restartCount,
            onSimulateRestart = onSimulateRestart,
            onClearStorage = onClearStorage,
        )
    }
}

@Composable
private fun CustomListenerExampleCard(
    state: CustomListenerExampleUiState,
    onCompactLayoutChange: (Boolean) -> Unit,
    onIncrementSavedCounter: () -> Unit,
    onDecrementSavedCounter: () -> Unit,
    onDraftNoteChange: (String) -> Unit,
    onSimulateRestart: () -> Unit,
    onClearStorage: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Syncs StateStore to a custom key-value backend (SharedPreferences) via listener without DataStore or kotlinx.serialization JSON.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Persisted Keys (CustomPersistenceKey)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Compact layout")
                    Switch(
                        checked = state.compactLayout,
                        onCheckedChange = onCompactLayoutChange,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Saved counter: ${state.savedCounter}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDecrementSavedCounter) { Text("-") }
                        OutlinedButton(onClick = onIncrementSavedCounter) { Text("+") }
                    }
                }

                OutlinedTextField(
                    value = state.draftNote,
                    onValueChange = onDraftNoteChange,
                    label = { Text("Draft note (nullable String)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "SharedPreferences Contents",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = state.storedEntriesSummary,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }

        RestartControlsRow(
            restartCount = state.restartCount,
            onSimulateRestart = onSimulateRestart,
            onClearStorage = onClearStorage,
        )
    }
}

@Composable
private fun RestartControlsRow(
    restartCount: Int,
    onSimulateRestart: () -> Unit,
    onClearStorage: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onSimulateRestart,
                modifier = Modifier.weight(1f),
            ) {
                Text("Simulate Fresh StateStore")
            }
            OutlinedButton(onClick = onClearStorage) {
                Text("Clear Disk")
            }
        }
        if (restartCount > 0) {
            Text(
                text = "Recreated StateStore $restartCount time(s) — persisted keys restored from storage.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PersistenceScreenDataStorePreview() {
    AppStateRecipesTheme {
        PersistenceScreenContent(
            dataStoreState = DataStoreExampleUiState(
                darkTheme = true,
                fontScale = ReadingFontScale.LARGE,
                restartCount = 1,
            ),
            onDarkThemeChange = {},
            onFontScaleChange = {},
            onSimulateDataStoreRestart = {},
            onClearDataStore = {},
            customState = CustomListenerExampleUiState(),
            onCompactLayoutChange = {},
            onIncrementSavedCounter = {},
            onDecrementSavedCounter = {},
            onDraftNoteChange = {},
            onSimulateCustomRestart = {},
            onClearCustomStorage = {},
        )
    }
}
