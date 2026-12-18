package com.moviebox.desktop.feature.player

import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.playback.PlaybackEngine
import com.moviebox.desktop.core.playback.PlaybackStatus
import com.moviebox.desktop.data.HistoryRepository
import com.moviebox.desktop.data.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlayerViewModel(
    val engine: PlaybackEngine,
    private val history: HistoryRepository,
    private val settings: SettingsRepository
) : MviViewModel<PlayerUiState, PlayerIntent, PlayerEffect>(PlayerUiState()) {

    init {
        scope.launch {
            engine.state.collect { pb ->
                setState { copy(playback = pb) }
            }
        }
        scope.launch {
            while (true) {
                delay(4_000L)
                persistCurrentProgress()
            }
        }
    }

    override fun onIntent(intent: PlayerIntent) {
        when (intent) {
            is PlayerIntent.Open -> scope.launch {
                val prefs = settings.settings.first()
                engine.setVolume(prefs.defaultVolume)
                engine.setSpeed(prefs.defaultPlaybackSpeed)

                val savedProgress = if (intent.startPositionMs > 0L) {
                    intent.startPositionMs
                } else {
                    history.getProgress(intent.source.sourceId)?.first ?: 0L
                }

                history.recordPlayback(
                    source = intent.source,
                    type = intent.linkedItem?.type ?: MediaType.MOVIE,
                    tmdbId = intent.linkedItem?.id,
                    posterPath = intent.linkedItem?.posterPath,
                    backdropPath = intent.linkedItem?.backdropPath
                )

                setState { copy(linkedItem = intent.linkedItem) }
                engine.load(intent.source, savedProgress)

                if (prefs.startFullscreenOnPlay && !state.value.isFullscreen) {
                    setState { copy(isFullscreen = true) }
                    sendEffect(PlayerEffect.FullscreenChanged(true))
                }
            }
            PlayerIntent.TogglePlayPause -> engine.togglePlayPause()
            is PlayerIntent.SeekTo -> engine.seekTo(intent.positionMs)
            is PlayerIntent.SeekBy -> engine.seekBy(intent.deltaMs)
            is PlayerIntent.SetVolume -> engine.setVolume(intent.volume)
            is PlayerIntent.SetSpeed -> engine.setSpeed(intent.speed)
            is PlayerIntent.SelectAudioTrack -> engine.selectAudioTrack(intent.trackId)
            is PlayerIntent.SelectSubtitleTrack -> engine.selectSubtitleTrack(intent.trackId)
            PlayerIntent.ToggleFullscreen -> {
                val next = !state.value.isFullscreen
                setState { copy(isFullscreen = next) }
                sendEffect(PlayerEffect.FullscreenChanged(next))
            }
            PlayerIntent.Retry -> engine.retry()
            PlayerIntent.Close -> scope.launch {
                persistCurrentProgress()
                engine.stop()
                if (state.value.isFullscreen) {
                    setState { copy(isFullscreen = false) }
                    sendEffect(PlayerEffect.FullscreenChanged(false))
                }
                sendEffect(PlayerEffect.NavigateBack)
            }
        }
    }

    private suspend fun persistCurrentProgress() {
        val pb = state.value.playback
        val src = pb.source ?: return
        if (pb.durationMs > 0L && (pb.status == PlaybackStatus.PLAYING || pb.status == PlaybackStatus.PAUSED)) {
            history.saveProgress(src.sourceId, pb.positionMs, pb.durationMs)
        }
    }
}
