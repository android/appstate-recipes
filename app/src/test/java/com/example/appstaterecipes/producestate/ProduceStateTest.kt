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

import androidx.appstate.transform.testing.transformTest
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProduceStateTest {

    @Test
    fun loadsSummaryAndArticlesConcurrentlyIntoContent() = transformTest {
        val backend = ControllableTopicBackend()
        val connectivity = FakeConnectivityMonitor(initialOnline = true)

        val viewModel = ProduceStateViewModel(
            backend = backend,
            connectivityMonitor = connectivity,
            scope = backgroundScope,
            dispatcher = testDispatcher,
        )
        advance()

        // Both suspending requests start concurrently while UI state remains Loading.
        assertEquals(ProduceStateUiState.Loading, viewModel.uiState.value)
        assertEquals(1, backend.summaryRequests.size)
        assertEquals(1, backend.articlesRequests.size)

        // Completing only the first request keeps UI state in Loading.
        backend.summaryRequests.last().complete(sampleSummary("Compose"))
        advance()
        assertEquals(ProduceStateUiState.Loading, viewModel.uiState.value)

        // Completing the second request transitions to Content.
        val expectedArticles = listOf(
            TopicArticle("c1", "Snapshot State Under the Hood", "A. Rivera", 98, 12),
            TopicArticle("c2", "Writing Stable Composable APIs", "M. Chen", 91, 3),
        )
        backend.articlesRequests.last().complete(expectedArticles)
        advance()

        val content = viewModel.uiState.value as ProduceStateUiState.Content
        assertEquals("Compose", content.summary.id)
        assertEquals(expectedArticles, content.articles)
        assertEquals(2, content.totalArticleCount)
    }

    @Test
    fun changingSortOrderOnlyRefetchesArticlesAndKeepsSummaryCached() = transformTest {
        val backend = ControllableTopicBackend()
        val connectivity = FakeConnectivityMonitor(initialOnline = true)

        val viewModel = ProduceStateViewModel(
            backend = backend,
            connectivityMonitor = connectivity,
            scope = backgroundScope,
            dispatcher = testDispatcher,
        )
        advance()

        backend.summaryRequests.last().complete(sampleSummary("Compose"))
        backend.articlesRequests.last().complete(
            listOf(TopicArticle("c1", "Popular Article", "A. Rivera", 98, 12)),
        )
        advance()
        assertTrue(viewModel.uiState.value is ProduceStateUiState.Content)

        // Changing sortOrder restarts only the articles request; summary stays cached.
        viewModel.selectSortOrder(ArticleSortOrder.RECENT)
        advance()
        advance()

        assertEquals(ProduceStateUiState.Loading, viewModel.uiState.value)
        assertEquals(1, backend.summaryRequests.size)
        assertEquals(2, backend.articlesRequests.size)

        val recentArticles = listOf(TopicArticle("c3", "Recent Article", "S. Patel", 86, 1))
        backend.articlesRequests.last().complete(recentArticles)
        advance()

        val content = viewModel.uiState.value as ProduceStateUiState.Content
        assertEquals("Compose", content.summary.id)
        assertEquals(recentArticles, content.articles)
    }

    @Test
    fun changingFilterQueryFiltersLocallyWithoutRefetching() = transformTest {
        val backend = ControllableTopicBackend()
        val connectivity = FakeConnectivityMonitor(initialOnline = true)

        val viewModel = ProduceStateViewModel(
            backend = backend,
            connectivityMonitor = connectivity,
            scope = backgroundScope,
            dispatcher = testDispatcher,
        )
        advance()

        backend.summaryRequests.last().complete(sampleSummary("Compose"))
        backend.articlesRequests.last().complete(
            listOf(
                TopicArticle("c1", "Snapshot State Under the Hood", "A. Rivera", 98, 12),
                TopicArticle("c2", "Side Effects and produceState Patterns", "S. Patel", 86, 1),
            ),
        )
        advance()

        viewModel.filterQueryState.setTextAndPlaceCursorAtEnd("produceState")
        advance()

        // Neither backend request was re-triggered.
        assertEquals(1, backend.summaryRequests.size)
        assertEquals(1, backend.articlesRequests.size)

        val content = viewModel.uiState.value as ProduceStateUiState.Content
        assertEquals(1, content.articles.size)
        assertEquals("c2", content.articles.single().id)
        assertEquals(2, content.totalArticleCount)
    }

    @Test
    fun changingTopicCancelsInFlightRequestsAndRefetchesBoth() = transformTest {
        val backend = ControllableTopicBackend()
        val connectivity = FakeConnectivityMonitor(initialOnline = true)

        val viewModel = ProduceStateViewModel(
            backend = backend,
            connectivityMonitor = connectivity,
            scope = backgroundScope,
            dispatcher = testDispatcher,
        )
        advance()

        assertEquals(1, backend.summaryRequests.size)
        assertEquals(1, backend.articlesRequests.size)

        // Switch topic before the first requests complete.
        viewModel.selectTopic("AppState")
        advance()
        advance()

        assertEquals(2, backend.summaryRequests.size)
        assertEquals(2, backend.articlesRequests.size)
        assertTrue(backend.cancelledSummaryCount >= 1)
        assertTrue(backend.cancelledArticlesCount >= 1)

        backend.summaryRequests.last().complete(sampleSummary("AppState"))
        backend.articlesRequests.last().complete(
            listOf(TopicArticle("a1", "Deriving UI State with Transform", "J. Woods", 95, 2)),
        )
        advance()

        val content = viewModel.uiState.value as ProduceStateUiState.Content
        assertEquals("AppState", content.summary.id)
        assertEquals("a1", content.articles.single().id)
    }

    @Test
    fun backendFailureProducesErrorAndRetryRecovers() = transformTest {
        val backend = ControllableTopicBackend()
        val connectivity = FakeConnectivityMonitor(initialOnline = true)

        val viewModel = ProduceStateViewModel(
            backend = backend,
            connectivityMonitor = connectivity,
            scope = backgroundScope,
            dispatcher = testDispatcher,
        )
        advance()

        backend.summaryRequests.last().complete(sampleSummary("Compose"))
        backend.articlesRequests.last().completeExceptionally(IOException("HTTP 503"))
        advance()

        val error = viewModel.uiState.value as ProduceStateUiState.Error
        assertEquals("HTTP 503", error.message)
        assertFalse(error.isOffline)

        // Retry restarts both requests and recovers to Content.
        viewModel.retry()
        advance()
        advance()

        assertEquals(ProduceStateUiState.Loading, viewModel.uiState.value)
        assertEquals(2, backend.summaryRequests.size)
        assertEquals(2, backend.articlesRequests.size)

        backend.summaryRequests.last().complete(sampleSummary("Compose"))
        backend.articlesRequests.last().complete(
            listOf(TopicArticle("c1", "Recovered Article", "A. Rivera", 98, 12)),
        )
        advance()

        val content = viewModel.uiState.value as ProduceStateUiState.Content
        assertEquals("Recovered Article", content.articles.single().title)
    }

    @Test
    fun goingOfflineCancelsInFlightRequestsAndReconnectingReloads() = transformTest {
        val backend = ControllableTopicBackend()
        val connectivity = FakeConnectivityMonitor(initialOnline = true)

        val viewModel = ProduceStateViewModel(
            backend = backend,
            connectivityMonitor = connectivity,
            scope = backgroundScope,
            dispatcher = testDispatcher,
        )
        advance()

        assertEquals(1, backend.summaryRequests.size)
        assertEquals(1, backend.articlesRequests.size)

        // Going offline removes produceState from composition and cancels in-flight requests.
        connectivity.setOnline(false)
        advance()
        advance()

        val offlineError = viewModel.uiState.value as ProduceStateUiState.Error
        assertTrue(offlineError.isOffline)
        assertEquals(1, backend.cancelledSummaryCount)
        assertEquals(1, backend.cancelledArticlesCount)

        // Reconnecting automatically re-composes produceState and starts fresh requests.
        connectivity.setOnline(true)
        advance()
        advance()

        assertEquals(ProduceStateUiState.Loading, viewModel.uiState.value)
        assertEquals(2, backend.summaryRequests.size)
        assertEquals(2, backend.articlesRequests.size)

        backend.summaryRequests.last().complete(sampleSummary("Compose"))
        backend.articlesRequests.last().complete(
            listOf(TopicArticle("c1", "Back Online", "A. Rivera", 98, 12)),
        )
        advance()

        val content = viewModel.uiState.value as ProduceStateUiState.Content
        assertEquals("Back Online", content.articles.single().title)
    }
}

private fun sampleSummary(topicId: String) = TopicSummary(
    id = topicId,
    title = topicId,
    description = "Summary for $topicId",
    followerCount = 1_000,
)

private class ControllableTopicBackend : TopicBackend {
    val summaryRequests = mutableListOf<CompletableDeferred<TopicSummary>>()
    val articlesRequests = mutableListOf<CompletableDeferred<List<TopicArticle>>>()
    var cancelledSummaryCount = 0
        private set
    var cancelledArticlesCount = 0
        private set

    override suspend fun fetchTopicSummary(topicId: String): TopicSummary {
        val deferred = CompletableDeferred<TopicSummary>()
        summaryRequests.add(deferred)
        return try {
            deferred.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            cancelledSummaryCount++
            throw e
        }
    }

    override suspend fun fetchTopicArticles(
        topicId: String,
        sortOrder: ArticleSortOrder,
    ): List<TopicArticle> {
        val deferred = CompletableDeferred<List<TopicArticle>>()
        articlesRequests.add(deferred)
        return try {
            deferred.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            cancelledArticlesCount++
            throw e
        }
    }
}
