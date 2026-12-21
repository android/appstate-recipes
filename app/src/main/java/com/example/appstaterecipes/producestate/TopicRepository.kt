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

import androidx.compose.runtime.Immutable
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ArticleSortOrder(val label: String) {
    POPULAR("Popular"),
    RECENT("Recent"),
}

@Immutable
data class TopicSummary(
    val id: String,
    val title: String,
    val description: String,
    val followerCount: Int,
)

@Immutable
data class TopicArticle(
    val id: String,
    val title: String,
    val author: String,
    val popularityScore: Int,
    val publishedDaysAgo: Int,
)

/**
 * Per-request loading result used by `produceState` blocks inside `transform`.
 */
sealed interface LoadResult<out T> {
    data object Loading : LoadResult<Nothing>
    data class Success<T>(val data: T) : LoadResult<T>
    data class Error(val message: String) : LoadResult<Nothing>
}

interface TopicBackend {
    suspend fun fetchTopicSummary(topicId: String): TopicSummary
    suspend fun fetchTopicArticles(topicId: String, sortOrder: ArticleSortOrder): List<TopicArticle>
}

interface ConnectivityMonitor {
    val isOnline: Flow<Boolean>
}

/**
 * Simulated connectivity monitor for the interactive sample screen.
 */
class FakeConnectivityMonitor(initialOnline: Boolean = true) : ConnectivityMonitor {
    private val onlineState = MutableStateFlow(initialOnline)
    override val isOnline: Flow<Boolean> = onlineState.asStateFlow()

    fun setOnline(online: Boolean) {
        onlineState.value = online
    }
}

/**
 * Simulated backend with short delays and an optional error toggle for the interactive sample.
 */
class FakeTopicBackend(
    private val summaryDelayMillis: Long = 350L,
    private val articlesDelayMillis: Long = 550L,
) : TopicBackend {
    @Volatile
    var shouldFail: Boolean = false

    override suspend fun fetchTopicSummary(topicId: String): TopicSummary {
        delay(summaryDelayMillis)
        if (shouldFail) {
            throw IOException("Backend unavailable while loading $topicId summary")
        }
        return sampleSummaries[topicId]
            ?: throw IllegalArgumentException("Unknown topic: $topicId")
    }

    override suspend fun fetchTopicArticles(
        topicId: String,
        sortOrder: ArticleSortOrder,
    ): List<TopicArticle> {
        delay(articlesDelayMillis)
        if (shouldFail) {
            throw IOException("Backend unavailable while loading $topicId articles")
        }
        val articles = sampleArticles[topicId].orEmpty()
        return when (sortOrder) {
            ArticleSortOrder.POPULAR -> articles.sortedByDescending { it.popularityScore }
            ArticleSortOrder.RECENT -> articles.sortedBy { it.publishedDaysAgo }
        }
    }
}

val availableTopics = listOf("Compose", "AppState", "Navigation")

private val sampleSummaries = mapOf(
    "Compose" to TopicSummary(
        id = "Compose",
        title = "Jetpack Compose",
        description = "Declarative UI toolkit and snapshot state system for Android.",
        followerCount = 48_200,
    ),
    "AppState" to TopicSummary(
        id = "AppState",
        title = "Jetpack AppState",
        description = "StateStore and Transform for sharing and deriving application state.",
        followerCount = 12_400,
    ),
    "Navigation" to TopicSummary(
        id = "Navigation",
        title = "Navigation 3",
        description = "Compose-native back stacks and adaptive scene navigation.",
        followerCount = 29_750,
    ),
)

private val sampleArticles = mapOf(
    "Compose" to listOf(
        TopicArticle("c1", "Snapshot State Under the Hood", "A. Rivera", 98, 12),
        TopicArticle("c2", "Writing Stable Composable APIs", "M. Chen", 91, 3),
        TopicArticle("c3", "Side Effects and produceState Patterns", "S. Patel", 86, 1),
    ),
    "AppState" to listOf(
        TopicArticle("a1", "Deriving UI State with Transform", "J. Woods", 95, 2),
        TopicArticle("a2", "Testing Transforms with transformTest", "B. Sagmoe", 89, 5),
        TopicArticle("a3", "Sharing State Across Windows with StateStore", "E. Morris", 93, 9),
    ),
    "Navigation" to listOf(
        TopicArticle("n1", "Modeling Back Stacks as Snapshot Lists", "D. Kim", 94, 4),
        TopicArticle("n2", "Adaptive List-Detail Scenes", "L. Gomez", 88, 1),
        TopicArticle("n3", "Deep Linking with Typed Keys", "R. Nair", 82, 14),
    ),
)
