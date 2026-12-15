# Media3 Audio Player Recipe

This recipe demonstrates how to observe a Media3 `ExoPlayer` inside `androidx.appstate.transform.transform` using the `@Composable` state holders from `androidx.media3:media3-ui-compose`, combined with local Compose state for track favorites.

## Key concepts

### 1. Dispatching `transform` onto `player.applicationLooper`

Media3 requires every `Player` read and `Player.Listener` registration to run on `player.applicationLooper`, whereas `transform` defaults to `Dispatchers.Default` (which throws `IllegalStateException` when reading a `Player`).

Pass `Handler(player.applicationLooper).asCoroutineDispatcher("Media3").immediate` as `transform`'s `dispatcher`:

```kotlin
class Media3ViewModel(
    private val player: Player,
    dispatcher: CoroutineDispatcher =
        Handler(player.applicationLooper).asCoroutineDispatcher("Media3").immediate,
) : ViewModel() {
    val uiState: State<Media3UiState> = transform(
        initialValue = Media3UiState(tracks = tracks),
        scope = viewModelScope,
        dispatcher = dispatcher,
    ) { state ->
        // media3-ui-compose state holders run on player.applicationLooper here.
        ...
    }
}
```

- **Why `.immediate`?** It isn't required for correctness — without it, every resumption still posts onto `player.applicationLooper`. Adding `.immediate` skips `Handler.post` when already on that looper (matching `viewModelScope`'s `Dispatchers.Main.immediate`).
- **Initial composition thread:** `transform` starts with `CoroutineStart.UNDISPATCHED`, so initial composition runs synchronously on the caller's thread before suspending. That works directly when `ExoPlayer` uses the default main looper and the `ViewModel` is constructed on the main thread; if you configure `ExoPlayer` with a custom background `Looper`, create and call `transform` on that same looper.
- **Testability:** Accepting `player: Player` and `dispatcher: CoroutineDispatcher` as constructor parameters lets tests substitute a fake `Player` (such as `SimpleBasePlayer` under Robolectric, since Media3's `Player.Events` uses `SparseBooleanArray`) and `testDispatcher` from `transform-testing`.

### 2. Reusing `media3-ui-compose` state holders alongside app state

Inside `transform`, Media3's `@UnstableApi` state holders (`rememberCurrentMediaItemState`, `rememberErrorState`, `rememberPlayPauseButtonState`, `rememberPreviousButtonState`, `rememberNextButtonState`, `rememberProgressStateWithTickInterval`, and `Player.observeState` for buffering) work without manual `Player.Listener` or `callbackFlow` boilerplate, and combine directly with `favoriteTrackIds` (`mutableStateOf<Set<String>>`) to produce `isCurrentFavorite` and `favoriteTrackIds`.

`Player` remains the single source of truth for playback state; transport actions call `Player` directly from `Media3ViewModel` (using `Util.handlePlayPauseButtonAction(player)` for play/pause/replay/retry).

### 3. Isolating 500ms progress updates

`Media3UiState` is a `@Stable` class backed by individual `mutableStateOf` and `mutableLongStateOf` properties updated in place via `transform { state -> ... state }`:

- `rememberProgressStateWithTickInterval(player, tickIntervalMs = 500L)` schedules updates with `delay()` every 500ms. Avoid `tickIntervalMs = 0` inside `transform`, because `0` delegates to `withFrameMillis` on `transform`'s unpaced headless clock rather than UI vsync.
- `PlaybackProgressSection` reads `uiState.currentPositionMs` and `uiState.durationMs` inside its own composable scope so 500ms ticks do not recompose the rest of the card or the playlist, and holds local scrub state while dragging so ticks do not fight the user's thumb.

## Scope and requirements

- **Playback lifecycle:** `ExoPlayer` is owned by `Media3ViewModel` (with `AudioAttributes` set for `USAGE_MEDIA` / `AUDIO_CONTENT_TYPE_MUSIC` and `handleAudioFocus = true`), paused in `Media3Activity.onStop()` when `!isChangingConfigurations`, and released in `onCleared()`. For background playback across screens or process restarts, host the player in a `MediaSessionService` and pass the connected `MediaController` (which also implements `Player`).
- **Network access:** Plays 4 public HTTPS MP3 sample tracks hosted by Media3's demo media bucket, which requires `android.permission.INTERNET` in `:app`.
