package com.moviebox.desktop.core.playback

import com.moviebox.desktop.core.model.PlayableSource

data class MediaTrack(
    val id: Int,
    val name: String
)

data class PlaybackCapabilities(
    val isEngineAvailable: Boolean = false,
    val canSeek: Boolean = false,
    val canChangeSpeed: Boolean = false,
    val canSelectAudioTrack: Boolean = false,
    val canSelectSubtitleTrack: Boolean = false,
    val canControlVolume: Boolean = false
)

sealed interface PlaybackError {
    val message: String

    data class EngineUnavailable(override val message: String) : PlaybackError
    data class MediaLoadFailed(override val message: String) : PlaybackError
    data class PlaybackFailed(override val message: String) : PlaybackError
}

enum class PlaybackStatus {
    IDLE,
    LOADING,
    BUFFERING,
    PLAYING,
    PAUSED,
    ENDED,
    ERROR
}

data class PlaybackState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val source: PlayableSource? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Int = 85,
    val playbackSpeed: Float = 1.0f,
    val bufferingPercent: Float = 0f,
    val audioTracks: List<MediaTrack> = emptyList(),
    val selectedAudioTrackId: Int? = null,
    val subtitleTracks: List<MediaTrack> = emptyList(),
    val selectedSubtitleTrackId: Int? = null,
    val capabilities: PlaybackCapabilities = PlaybackCapabilities(),
    val error: PlaybackError? = null
) {
    val isPlaying: Boolean get() = status == PlaybackStatus.PLAYING
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
