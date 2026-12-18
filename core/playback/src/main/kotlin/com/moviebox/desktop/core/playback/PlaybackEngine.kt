package com.moviebox.desktop.core.playback

import com.moviebox.desktop.core.model.PlayableSource
import kotlinx.coroutines.flow.StateFlow
import java.awt.Component

/**
 * Provider-independent desktop playback contract.
 * UI and ViewModels interact solely with this interface, never directly with LibVLC.
 */
interface PlaybackEngine {
    val state: StateFlow<PlaybackState>

    fun videoSurface(): Component?
    fun load(source: PlayableSource, startPositionMs: Long = 0L)
    fun play()
    fun pause()
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun seekBy(deltaMs: Long)
    fun setVolume(volume: Int)
    fun setSpeed(speed: Float)
    fun selectAudioTrack(trackId: Int)
    fun selectSubtitleTrack(trackId: Int)
    fun retry()
    fun stop()
    fun release()
}
