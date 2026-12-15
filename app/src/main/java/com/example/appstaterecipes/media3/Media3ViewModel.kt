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

package com.example.appstaterecipes.media3

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.appstate.transform.transform
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.state.observeState
import androidx.media3.ui.compose.state.rememberCurrentMediaItemState
import androidx.media3.ui.compose.state.rememberErrorState
import androidx.media3.ui.compose.state.rememberNextButtonState
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberPreviousButtonState
import androidx.media3.ui.compose.state.rememberProgressStateWithTickInterval
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.android.asCoroutineDispatcher

private const val PROGRESS_TICK_INTERVAL_MS = 500L

data class AudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val uri: String,
)

val samplePlaylist: List<AudioTrack> = listOf(
    AudioTrack(
        id = "kyoto-waking-up",
        title = "The Way Of Waking Up",
        artist = "The Kyoto Connection",
        uri = "https://storage.googleapis.com/exoplayer-test-media-1/mp3/The_Kyoto_Connection_-_Wake_Up/01_-_Intro_-_The_Way_Of_Waking_Up_feat_Alan_Watts.mp3",
    ),
    AudioTrack(
        id = "kai-engel-intro",
        title = "Intro (Irsen's Tale)",
        artist = "Kai Engel",
        uri = "https://storage.googleapis.com/exoplayer-test-media-1/mp3/Kai_Engel_-_Irsens_Tale/01_-_Intro_udonthear.mp3",
    ),
    AudioTrack(
        id = "jazz-in-paris",
        title = "Jazz In Paris",
        artist = "Media Right Productions",
        uri = "https://storage.googleapis.com/exoplayer-test-media-1/mp3/Jazz_In_Paris.mp3",
    ),
    AudioTrack(
        id = "on-the-bach",
        title = "On the Bach",
        artist = "Jingle Punks",
        uri = "https://storage.googleapis.com/exoplayer-test-media-1/mp3/On_the_Bach.mp3",
    ),
)

// [START media3_stable_state]
@Stable
class Media3UiState(
    val tracks: List<AudioTrack> = samplePlaylist,
    currentTrackId: String? = tracks.firstOrNull()?.id,
    currentTitle: String = tracks.firstOrNull()?.title.orEmpty(),
    currentArtist: String = tracks.firstOrNull()?.artist.orEmpty(),
    isCurrentFavorite: Boolean = false,
    favoriteTrackIds: Set<String> = emptySet(),
    isBuffering: Boolean = false,
    showPlayButton: Boolean = true,
    isPlayPauseEnabled: Boolean = false,
    isPreviousEnabled: Boolean = false,
    isNextEnabled: Boolean = false,
    currentPositionMs: Long = 0L,
    durationMs: Long = 0L,
    errorMessage: String? = null,
) {
    var currentTrackId by mutableStateOf(currentTrackId)
        internal set
    var currentTitle by mutableStateOf(currentTitle)
        internal set
    var currentArtist by mutableStateOf(currentArtist)
        internal set
    var isCurrentFavorite by mutableStateOf(isCurrentFavorite)
        internal set
    var favoriteTrackIds by mutableStateOf(favoriteTrackIds)
        internal set
    var isBuffering by mutableStateOf(isBuffering)
        internal set
    var showPlayButton by mutableStateOf(showPlayButton)
        internal set
    var isPlayPauseEnabled by mutableStateOf(isPlayPauseEnabled)
        internal set
    var isPreviousEnabled by mutableStateOf(isPreviousEnabled)
        internal set
    var isNextEnabled by mutableStateOf(isNextEnabled)
        internal set
    var currentPositionMs by mutableLongStateOf(currentPositionMs)
        internal set
    var durationMs by mutableLongStateOf(durationMs)
        internal set
    var errorMessage by mutableStateOf(errorMessage)
        internal set
}
// [END media3_stable_state]

class Media3ViewModel(
    private val player: Player,
    private val ownsPlayer: Boolean = true,
    tracks: List<AudioTrack> = samplePlaylist,
    dispatcher: CoroutineDispatcher =
        Handler(player.applicationLooper).asCoroutineDispatcher("Media3").immediate,
) : ViewModel() {
    private var favoriteTrackIds by mutableStateOf<Set<String>>(emptySet())

    init {
        if (player.mediaItemCount == 0 && tracks.isNotEmpty()) {
            val mediaItems = tracks.map { track ->
                MediaItem.Builder()
                    .setMediaId(track.id)
                    .setUri(track.uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(track.title)
                            .setArtist(track.artist)
                            .build(),
                    )
                    .build()
            }
            player.setMediaItems(mediaItems)
            player.prepare()
        }
    }

    // [START media3_transform_usage]
    @OptIn(UnstableApi::class)
    val uiState: State<Media3UiState> = transform(
        initialValue = Media3UiState(tracks = tracks),
        scope = viewModelScope,
        dispatcher = dispatcher,
    ) { state ->
        val currentMediaItem = rememberCurrentMediaItemState(player)
        val errorState = rememberErrorState(player)
        val isBuffering by produceState(
            initialValue = player.playbackState == Player.STATE_BUFFERING,
            key1 = player,
        ) {
            player.observeState(Player.EVENT_PLAYBACK_STATE_CHANGED) {
                value = it.playbackState == Player.STATE_BUFFERING
            }.observe()
        }
        val playPauseState = rememberPlayPauseButtonState(player)
        val previousState = rememberPreviousButtonState(player)
        val nextState = rememberNextButtonState(player)
        val progressState = rememberProgressStateWithTickInterval(
            player = player,
            tickIntervalMs = PROGRESS_TICK_INTERVAL_MS,
        )

        val currentId = currentMediaItem.mediaItem?.mediaId
        val fallbackTrack = tracks.firstOrNull { it.id == currentId }
        val durationMs = progressState.durationMs
            .takeIf { it > 0L && it != C.TIME_UNSET }
            ?: 0L
        val positionMs = if (durationMs > 0L) {
            progressState.currentPositionMs.coerceIn(0L, durationMs)
        } else {
            0L
        }

        state.currentTrackId = currentId
        state.currentTitle = currentMediaItem.mediaMetadata.title
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: fallbackTrack?.title.orEmpty()
        state.currentArtist = currentMediaItem.mediaMetadata.artist
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: fallbackTrack?.artist.orEmpty()
        state.favoriteTrackIds = favoriteTrackIds
        state.isCurrentFavorite = currentId != null && currentId in favoriteTrackIds
        state.isBuffering = isBuffering
        state.showPlayButton = playPauseState.showPlay
        state.isPlayPauseEnabled = playPauseState.isEnabled
        state.isPreviousEnabled = previousState.isEnabled
        state.isNextEnabled = nextState.isEnabled
        state.currentPositionMs = positionMs
        state.durationMs = durationMs
        state.errorMessage = errorState.error?.let { error ->
            error.localizedMessage ?: error.errorCodeName
        }

        state
    }
    // [END media3_transform_usage]

    @OptIn(UnstableApi::class)
    fun togglePlayPause() {
        Util.handlePlayPauseButtonAction(player)
    }

    fun skipToPrevious() {
        if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS)) {
            player.seekToPrevious()
        }
    }

    fun skipToNext() {
        if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)) {
            player.seekToNext()
        }
    }

    fun selectTrack(index: Int) {
        if (index in 0 until player.mediaItemCount) {
            player.seekTo(index, C.TIME_UNSET)
            player.prepare()
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        if (player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
            player.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    fun toggleFavorite(trackId: String) {
        favoriteTrackIds = if (trackId in favoriteTrackIds) {
            favoriteTrackIds - trackId
        } else {
            favoriteTrackIds + trackId
        }
    }

    fun toggleCurrentFavorite() {
        uiState.value.currentTrackId?.let(::toggleFavorite)
    }

    fun retry() {
        player.prepare()
        player.play()
    }

    fun pause() {
        player.pause()
    }

    override fun onCleared() {
        if (ownsPlayer) {
            player.release()
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build()
                val player = ExoPlayer.Builder(appContext)
                    .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
                    .build()
                Media3ViewModel(player = player)
            }
        }
    }
}
