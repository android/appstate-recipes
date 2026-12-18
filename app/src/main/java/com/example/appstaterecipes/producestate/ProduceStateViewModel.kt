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

import androidx.appstate.transform.transform
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

@Immutable
sealed interface ProduceStateUiState {
    data object Loading : ProduceStateUiState

    @Immutable
    data class Content(
        val summary: TopicSummary,
        val articles: List<TopicArticle>,
        val totalArticleCount: Int,
    ) : ProduceStateUiState

    @Immutable
    data class Error(
        val message: String,
        val isOffline: Boolean = false,
    ) : ProduceStateUiState
}

// [START produce_state_viewmodel]
/**
 * Demonstrates combining two suspending backend requests with UI inputs and connectivity state
 * using `produceState` inside `transform`.
 *
 * Why `produceState` inside `transform` instead of `init { fetch() }`:
 * - Reactive data loading tied to inputs (topic, sort order, connectivity, retry) belongs inside
 *   `transform` via `produceState`, which handles concurrency, independent keying, and automatic
 *   cancellation when inputs change or connectivity drops.
 * - Reserve imperative `viewModelScope.launch` methods outside `transform` for user-triggered
 *   mutations or one-shot actions (such as saving or deleting).
 */
class ProduceStateViewModel(
    private val backend: TopicBackend,
    private val connectivityMonitor: ConnectivityMonitor,
    scope: CoroutineScope? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    var selectedTopic by mutableStateOf(availableTopics.first())
        private set

    var sortOrder by mutableStateOf(ArticleSortOrder.POPULAR)
        private set

    val filterQueryState = TextFieldState()

    private var retryTrigger by mutableIntStateOf(0)

    // `transform`'s lambda is `@Composable` (not `suspend`) so it can recompose quickly whenever
    // any tracked state changes. Use `produceState` to bridge suspending calls into `State<T>`.
    val uiState: State<ProduceStateUiState> = transform<ProduceStateUiState>(
        initialValue = ProduceStateUiState.Loading,
        scope = scope ?: viewModelScope,
        dispatcher = dispatcher,
    ) {
        val isOnline by connectivityMonitor.isOnline.collectAsState(initial = true)
        val topic = selectedTopic
        val sort = sortOrder
        val retry = retryTrigger
        // Read local UI input without passing it as a `produceState` key, so typing filters the
        // loaded articles synchronously without re-triggering either backend request.
        val filterQuery = filterQueryState.text.toString().trim()

        // Returning early while offline removes both `produceState` calls from composition,
        // automatically cancelling in-flight requests and reloading once connectivity returns.
        if (!isOnline) {
            return@transform ProduceStateUiState.Error(
                message = "You're offline. Reconnect to load $topic.",
                isOffline = true,
            )
        }

        // Request 1: runs concurrently with Request 2. Keyed only on `topic` and `retry`, so
        // changing `sortOrder` keeps the loaded summary cached without refetching it.
        val summaryResult by produceState<LoadResult<TopicSummary>>(
            initialValue = LoadResult.Loading,
            topic,
            retry,
        ) {
            // `initialValue` only applies on initial composition; reset to Loading on key changes
            // so stale data from the previous topic isn't shown while the new request is in flight.
            value = LoadResult.Loading
            value = try {
                LoadResult.Success(backend.fetchTopicSummary(topic))
            } catch (e: CancellationException) {
                // Always rethrow CancellationException so Compose cancels stale requests cleanly.
                throw e
            } catch (e: Exception) {
                LoadResult.Error(e.message ?: "Failed to load topic summary")
            }
        }

        // Request 2: runs concurrently with Request 1 and restarts when `topic`, `sort`, or `retry`
        // changes.
        val articlesResult by produceState<LoadResult<List<TopicArticle>>>(
            initialValue = LoadResult.Loading,
            topic,
            sort,
            retry,
        ) {
            value = LoadResult.Loading
            value = try {
                LoadResult.Success(backend.fetchTopicArticles(topic, sort))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadResult.Error(e.message ?: "Failed to load articles")
            }
        }

        // Combine both request results with the local filter into a single Loading/Content/Error state.
        when {
            summaryResult is LoadResult.Error -> ProduceStateUiState.Error(
                message = (summaryResult as LoadResult.Error).message,
            )
            articlesResult is LoadResult.Error -> ProduceStateUiState.Error(
                message = (articlesResult as LoadResult.Error).message,
            )
            summaryResult is LoadResult.Success && articlesResult is LoadResult.Success -> {
                val allArticles = (articlesResult as LoadResult.Success).data
                val filteredArticles = if (filterQuery.isEmpty()) {
                    allArticles
                } else {
                    allArticles.filter { article ->
                        article.title.contains(filterQuery, ignoreCase = true) ||
                            article.author.contains(filterQuery, ignoreCase = true)
                    }
                }
                ProduceStateUiState.Content(
                    summary = (summaryResult as LoadResult.Success).data,
                    articles = filteredArticles,
                    totalArticleCount = allArticles.size,
                )
            }
            else -> ProduceStateUiState.Loading
        }
    }

    fun selectTopic(topic: String) {
        selectedTopic = topic
    }

    fun selectSortOrder(order: ArticleSortOrder) {
        sortOrder = order
    }

    fun retry() {
        retryTrigger++
    }
}
// [END produce_state_viewmodel]
