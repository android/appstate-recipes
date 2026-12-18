# Combining Suspending Requests with `produceState` Inside `transform`

This recipe demonstrates the idiomatic way to combine **two suspending backend requests** inside a `ViewModel`'s `transform` block using `produceState`, alongside **UI inputs** (`selectedTopic`, `sortOrder`, `filterQueryState`, and `retryTrigger`) and **network connectivity state** (`connectivityMonitor.isOnline`), into a single `Loading` / `Content` / `Error` UI state.

---

## Why `produceState` Inside `transform`?

- **Why `transform` isn't `suspend`**: `transform`'s `onUpdate` block is `@Composable` so it can recompose quickly whenever any tracked state changes. Just as in Compose UI, `produceState` is the bridge for running suspending work and exposing its result as `State<T>`.
- **`produceState` inside `transform` vs. imperative `fetch()` in `init`**: Keep imperative `fetch()` or `viewModelScope.launch` methods outside `transform` for user-triggered mutations or one-shot actions (such as submitting a form, saving, or deleting). For reactive data loading that depends on UI selections, sort order, connectivity, or retry triggers, calling `produceState` inside `transform` handles concurrency, independent keying, and automatic cancellation without manual `Job` management.

---

## Code Overview

Inside `ProduceStateViewModel.uiState`:

```kotlin
val uiState: State<ProduceStateUiState> = transform<ProduceStateUiState>(
    initialValue = ProduceStateUiState.Loading,
    scope = viewModelScope,
) {
    val isOnline by connectivityMonitor.isOnline.collectAsState(initial = true)
    val topic = selectedTopic
    val sort = sortOrder
    val retry = retryTrigger
    val filterQuery = filterQueryState.text.toString().trim()

    if (!isOnline) {
        return@transform ProduceStateUiState.Error(
            message = "You're offline. Reconnect to load $topic.",
            isOffline = true,
        )
    }

    val summaryResult by produceState<LoadResult<TopicSummary>>(
        initialValue = LoadResult.Loading,
        topic,
        retry,
    ) {
        value = LoadResult.Loading
        value = try {
            LoadResult.Success(backend.fetchTopicSummary(topic))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e.message ?: "Failed to load topic summary")
        }
    }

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
```

---

## How It Works

1. **Concurrent execution with independent keys**:
   - Calling two `produceState` blocks inside `transform` launches both suspending requests concurrently.
   - Each `produceState` only restarts when its own keys change: changing `sortOrder` restarts `fetchTopicArticles` while keeping `summaryResult` cached, and typing in `filterQueryState` filters the loaded list synchronously without restarting either request.
2. **Connectivity gating via early return**:
   - Reading `connectivityMonitor.isOnline.collectAsState(initial = true)` at the top of `transform` and returning `ProduceStateUiState.Error(..., isOffline = true)` early removes both `produceState` blocks from composition while offline.
   - Compose automatically cancels any in-flight backend requests when offline and re-launches them as soon as `isOnline` becomes `true` again.
3. **Resetting to `Loading` when keys change**:
   - `produceState`'s `initialValue` is only used on first composition. Setting `value = LoadResult.Loading` at the start of the producer block ensures stale results aren't shown while a new topic or sort order is loading.
4. **Structured concurrency hygiene**:
   - Catching and rethrowing `CancellationException` before `catch (e: Exception)` ensures Compose can cleanly cancel stale requests when keys change or connectivity drops without turning cancellation into a UI error state.

---

## Comparing `produceState` in `transform` vs. `Flow.combine` / `flatMapLatest`

- **With `Flow`**: Combining two suspending calls with different dependencies (`topic` vs. `topic + sort`), a local `TextFieldState` filter, and a connectivity `Flow` typically requires bridging `snapshotFlow`, wiring separate `flatMapLatest` chains (or `combine` + `coroutineScope { async {} }`), sharing intermediate flows, and converting back with `stateIn`.
- **With `transform` + `produceState`**: Every input (`State<T>`, `TextFieldState`, `Flow`, and `suspend` functions) is read in one flat `@Composable` block with automatic cancellation, independent request keying, and deterministic testing via `transformTest`.
