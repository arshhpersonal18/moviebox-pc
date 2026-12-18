package com.moviebox.desktop.feature.player

import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState
import com.moviebox.desktop.core.playback.PlaybackState

data class PlayerUiState(
    val playback: PlaybackState = PlaybackState(),
    val source: PlayableSource? = null,
    val linkedItem: MediaItem? = null,
    val isFullscreen: Boolean = false
) : UiState

sealed interface PlayerIntent : UiIntent {
    data class Open(
        val source: PlayableSource,
        val startPositionMs: Long = 0L,
        val linkedItem: MediaItem? = null
    ) : PlayerIntent
    data class SwitchServer(val serverId: String) : PlayerIntent
    data class SkipEpisode(val delta: Int) : PlayerIntent
    data object TogglePlayPause : PlayerIntent
    data class SeekTo(val positionMs: Long) : PlayerIntent
    data class SeekBy(val deltaMs: Long) : PlayerIntent
    data class SetVolume(val volume: Int) : PlayerIntent
    data class SetSpeed(val speed: Float) : PlayerIntent
    data class SelectAudioTrack(val trackId: Int) : PlayerIntent
    data class SelectSubtitleTrack(val trackId: Int) : PlayerIntent
    data object ToggleFullscreen : PlayerIntent
    data object Retry : PlayerIntent
    data object Close : PlayerIntent
}

sealed interface PlayerEffect : UiEffect {
    data class FullscreenChanged(val fullscreen: Boolean) : PlayerEffect
    data object NavigateBack : PlayerEffect
}
