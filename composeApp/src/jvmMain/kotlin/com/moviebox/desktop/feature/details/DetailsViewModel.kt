package com.moviebox.desktop.feature.details

import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.data.CatalogRepository
import com.moviebox.desktop.data.HistoryRepository
import com.moviebox.desktop.data.LibraryRepository
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val history: HistoryRepository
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
            is DetailsIntent.OpenSimilar -> sendEffect(DetailsEffect.NavigateToDetails(intent.item))
            is DetailsIntent.PlayLocalSource -> sendEffect(
                DetailsEffect.NavigateToPlayer(intent.source, state.value.details?.item)
            )
        }
    }

    private fun load(type: MediaType, id: Int) {
        currentType = type
        currentId = id
        scope.launch {
            setState { copy(isLoading = true, error = null, details = null, episodes = emptyList()) }
            val saved = library.isInWatchlist(type, id)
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
                            selectedSeason = firstSeason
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
