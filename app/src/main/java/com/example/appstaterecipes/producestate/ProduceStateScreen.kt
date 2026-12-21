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

package com.example.appstaterecipes.producestate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.appstaterecipes.ui.excludeBottom
import com.example.appstaterecipes.ui.onlyBottom
import com.example.appstaterecipes.ui.plus
import com.example.appstaterecipes.ui.theme.AppStateRecipesTheme

@Composable
fun ProduceStateScreen(
    viewModel: ProduceStateViewModel,
    isOnline: Boolean,
    onOnlineChange: (Boolean) -> Unit,
    simulateError: Boolean,
    onSimulateErrorChange: (Boolean) -> Unit,
) {
    val uiState by viewModel.uiState
    ProduceStateScreenContent(
        uiState = uiState,
        selectedTopic = viewModel.selectedTopic,
        onSelectTopic = viewModel::selectTopic,
        sortOrder = viewModel.sortOrder,
        onSelectSortOrder = viewModel::selectSortOrder,
        filterQueryState = viewModel.filterQueryState,
        onRetry = viewModel::retry,
        isOnline = isOnline,
        onOnlineChange = onOnlineChange,
        simulateError = simulateError,
        onSimulateErrorChange = onSimulateErrorChange,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProduceStateScreenContent(
    uiState: ProduceStateUiState,
    selectedTopic: String,
    onSelectTopic: (String) -> Unit,
    sortOrder: ArticleSortOrder,
    onSelectSortOrder: (ArticleSortOrder) -> Unit,
    filterQueryState: TextFieldState,
    onRetry: () -> Unit,
    isOnline: Boolean,
    onOnlineChange: (Boolean) -> Unit,
    simulateError: Boolean,
    onSimulateErrorChange: (Boolean) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Combining Requests with produceState") },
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
            ControlsPanel(
                selectedTopic = selectedTopic,
                onSelectTopic = onSelectTopic,
                sortOrder = sortOrder,
                onSelectSortOrder = onSelectSortOrder,
                filterQueryState = filterQueryState,
                isOnline = isOnline,
                onOnlineChange = onOnlineChange,
                simulateError = simulateError,
                onSimulateErrorChange = onSimulateErrorChange,
            )

            when (uiState) {
                ProduceStateUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Loading $selectedTopic...",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                is ProduceStateUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = if (uiState.isOffline) "Offline" else "Unable to load",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = uiState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                if (!uiState.isOffline) {
                                    Button(onClick = onRetry) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }

                is ProduceStateUiState.Content -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(16.dp) + innerPadding.onlyBottom(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = uiState.summary.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = uiState.summary.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = "${uiState.summary.followerCount} followers",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Articles (${uiState.articles.size} of ${uiState.totalArticleCount})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        items(uiState.articles, key = { it.id }) { article ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = article.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = "${article.author} · Score ${article.popularityScore} · ${article.publishedDaysAgo}d ago",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsPanel(
    selectedTopic: String,
    onSelectTopic: (String) -> Unit,
    sortOrder: ArticleSortOrder,
    onSelectSortOrder: (ArticleSortOrder) -> Unit,
    filterQueryState: TextFieldState,
    isOnline: Boolean,
    onOnlineChange: (Boolean) -> Unit,
    simulateError: Boolean,
    onSimulateErrorChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            availableTopics.forEach { topic ->
                FilterChip(
                    selected = selectedTopic == topic,
                    onClick = { onSelectTopic(topic) },
                    label = { Text(topic) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Sort:",
                style = MaterialTheme.typography.labelLarge,
            )
            ArticleSortOrder.entries.forEach { order ->
                FilterChip(
                    selected = sortOrder == order,
                    onClick = { onSelectSortOrder(order) },
                    label = { Text(order.label) },
                )
            }
        }

        OutlinedTextField(
            state = filterQueryState,
            label = { Text("Filter loaded articles locally") },
            modifier = Modifier.fillMaxWidth(),
            lineLimits = TextFieldLineLimits.SingleLine,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Online", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isOnline, onCheckedChange = onOnlineChange)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Fail requests", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = simulateError, onCheckedChange = onSimulateErrorChange)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProduceStateScreenContentPreview() {
    AppStateRecipesTheme {
        ProduceStateScreenContent(
            uiState = ProduceStateUiState.Content(
                summary = TopicSummary(
                    id = "AppState",
                    title = "Jetpack AppState",
                    description = "StateStore and Transform for sharing and deriving application state.",
                    followerCount = 12_400,
                ),
                articles = listOf(
                    TopicArticle("a1", "Deriving UI State with Transform", "J. Woods", 95, 2),
                    TopicArticle("a2", "Testing Transforms with transformTest", "B. Sagmoe", 89, 5),
                ),
                totalArticleCount = 3,
            ),
            selectedTopic = "AppState",
            onSelectTopic = {},
            sortOrder = ArticleSortOrder.POPULAR,
            onSelectSortOrder = {},
            filterQueryState = rememberTextFieldState(),
            onRetry = {},
            isOnline = true,
            onOnlineChange = {},
            simulateError = false,
            onSimulateErrorChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProduceStateScreenErrorPreview() {
    AppStateRecipesTheme {
        ProduceStateScreenContent(
            uiState = ProduceStateUiState.Error(
                message = "Backend unavailable while loading AppState articles",
                isOffline = false,
            ),
            selectedTopic = "AppState",
            onSelectTopic = {},
            sortOrder = ArticleSortOrder.POPULAR,
            onSelectSortOrder = {},
            filterQueryState = rememberTextFieldState(),
            onRetry = {},
            isOnline = true,
            onOnlineChange = {},
            simulateError = true,
            onSimulateErrorChange = {},
        )
    }
}
