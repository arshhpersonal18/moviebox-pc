package com.moviebox.desktop.feature.player

import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.StreamingServers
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
                val embedded = intent.source as? PlayableSource.Embedded
                setState {
                    copy(
                        source = intent.source,
                        linkedItem = intent.linkedItem
                    )
                }
                persistEmbedded(intent.source, intent.linkedItem)

                if (embedded != null) {
                    if (state.value.playback.source != null) engine.stop()
                } else {
                    engine.setVolume(prefs.defaultVolume)
                    engine.setSpeed(prefs.defaultPlaybackSpeed)
                    val savedProgress = if (intent.startPositionMs > 0L) {
                        intent.startPositionMs
                    } else {
                        history.getProgress(intent.source.sourceId)?.first ?: 0L
                    }
                    engine.load(intent.source, savedProgress)
                }

                if (prefs.startFullscreenOnPlay && !state.value.isFullscreen) {
                    setState { copy(isFullscreen = true) }
                    sendEffect(PlayerEffect.FullscreenChanged(true))
                }
            }
            is PlayerIntent.SwitchServer -> scope.launch {
                val cur = state.value.source as? PlayableSource.Embedded ?: return@launch
                val next = StreamingServers.embed(
                    serverId = intent.serverId,
                    type = cur.mediaType,
                    tmdbId = cur.tmdbId,
                    title = cur.title,
                    season = cur.season,
                    episode = cur.episode,
                    episodeTitle = cur.episodeTitle
                )
                switchEmbedded(next)
            }
            is PlayerIntent.SkipEpisode -> scope.launch {
                val cur = state.value.source as? PlayableSource.Embedded ?: return@launch
                if (cur.mediaType != MediaType.TV) return@launch
                val target = cur.episode + intent.delta
                if (target < 1) return@launch
                val next = StreamingServers.embed(
                    serverId = cur.providerId,
                    type = MediaType.TV,
                    tmdbId = cur.tmdbId,
                    title = cur.title,
                    season = cur.season,
                    episode = target,
                    episodeTitle = null
                )
                switchEmbedded(next)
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

    private suspend fun switchEmbedded(next: PlayableSource.Embedded) {
        setState { copy(source = next) }
        persistEmbedded(next, state.value.linkedItem)
    }

    private suspend fun persistEmbedded(source: PlayableSource, linked: MediaItem?) {
        val embedded = source as? PlayableSource.Embedded ?: return
        history.recordPlayback(
            source = source,
            type = linked?.type ?: embedded.mediaType,
            tmdbId = linked?.id ?: embedded.tmdbId,
            posterPath = linked?.posterPath,
            backdropPath = linked?.backdropPath,
            seasonNumber = embedded.season.takeIf { embedded.mediaType == MediaType.TV },
            episodeNumber = embedded.episode.takeIf { embedded.mediaType == MediaType.TV },
            episodeName = embedded.episodeTitle
        )
    }

    private suspend fun persistCurrentProgress() {
        if (state.value.source is PlayableSource.Embedded) return
        val pb = state.value.playback
        val src = pb.source ?: return
        if (pb.durationMs > 0L && (pb.status == PlaybackStatus.PLAYING || pb.status == PlaybackStatus.PAUSED)) {
            history.saveProgress(src.sourceId, pb.positionMs, pb.durationMs)
        }
    }
}
