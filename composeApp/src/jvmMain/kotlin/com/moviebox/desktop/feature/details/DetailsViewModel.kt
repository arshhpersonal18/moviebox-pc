package com.moviebox.desktop.feature.details

import com.moviebox.desktop.core.model.Episode
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.data.CatalogRepository
import com.moviebox.desktop.data.HistoryRepository
import com.moviebox.desktop.data.LibraryRepository
import com.moviebox.desktop.data.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val history: HistoryRepository,
    private val settings: SettingsRepository
) : MviViewModel<DetailsState, DetailsIntent, DetailsEffect>(DetailsState()) {

    private var currentType: MediaType = MediaType.MOVIE
    private var currentId: Int = 0

    override fun onIntent(intent: DetailsIntent) {
        when (intent) {
            is DetailsIntent.Load -> load(intent.type, intent.id)
            DetailsIntent.ToggleWatchlist -> scope.launch {
                val item = state.value.details?.item ?: return@launch
                val added = library.toggleWatchlist(item)
                setState { copy(isInWatchlist = added) }
                sendEffect(DetailsEffect.ShowMessage(if (added) "Added to My List" else "Removed from My List"))
            }
            is DetailsIntent.SelectSeason -> loadEpisodes(intent.seasonNumber)
            is DetailsIntent.SelectServer -> {
                setState { copy(selectedServerId = StreamingServers.byId(intent.serverId).id) }
            }
            is DetailsIntent.PlayEmbedded -> playEmbedded(intent.episode)
            is DetailsIntent.OpenSimilar -> sendEffect(DetailsEffect.NavigateToDetails(intent.item))
            is DetailsIntent.PlayLocalSource -> sendEffect(
                DetailsEffect.NavigateToPlayer(intent.source, state.value.details?.item)
            )
        }
    }

    private fun playEmbedded(episode: Episode?) {
        val item = state.value.details?.item ?: return
        val s = state.value
        val source = if (item.type == MediaType.TV) {
            val ep = episode ?: s.episodes.firstOrNull { it.number == 1 } ?: s.episodes.firstOrNull()
            StreamingServers.embed(
                serverId = s.selectedServerId,
                type = MediaType.TV,
                tmdbId = item.id,
                title = item.title,
                season = s.selectedSeason,
                episode = ep?.number ?: 1,
                episodeTitle = ep?.name
            )
        } else {
            StreamingServers.embed(
                serverId = s.selectedServerId,
                type = MediaType.MOVIE,
                tmdbId = item.id,
                title = item.title
            )
        }
        sendEffect(DetailsEffect.NavigateToPlayer(source, item))
    }

    private fun load(type: MediaType, id: Int) {
        currentType = type
        currentId = id
        scope.launch {
            setState { copy(isLoading = true, error = null, details = null, episodes = emptyList()) }
            val saved = library.isInWatchlist(type, id)
            val prefs = settings.settings.first()
            when (val res = catalog.details(type, id)) {
                is NetworkResult.Success -> {
                    val details = res.data
                    history.recordView(details.item)
                    val firstSeason = details.seasons.firstOrNull()?.number ?: 1
                    setState {
                        copy(
                            isLoading = false,
                            details = details,
                            isInWatchlist = saved,
                            selectedSeason = firstSeason,
                            selectedServerId = prefs.defaultStreamingServerId
                        )
                    }
                    if (type == MediaType.TV && details.seasons.isNotEmpty()) {
                        loadEpisodes(firstSeason)
                    }
                }
                is NetworkResult.Failure -> setState {
                    copy(isLoading = false, error = res.error.userMessage())
                }
            }
        }
    }

    private fun loadEpisodes(seasonNumber: Int) {
        setState { copy(selectedSeason = seasonNumber, episodesLoading = true) }
        scope.launch {
            val eps = when (val res = catalog.seasonEpisodes(currentId, seasonNumber)) {
                is NetworkResult.Success -> res.data
                is NetworkResult.Failure -> emptyList()
            }
            setState { copy(episodes = eps, episodesLoading = false) }
        }
    }
}
