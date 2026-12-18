package com.moviebox.desktop.feature.home

import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.data.CatalogRepository
import com.moviebox.desktop.data.HistoryRepository
import com.moviebox.desktop.data.LibraryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class HomeViewModel(
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val history: HistoryRepository
) : MviViewModel<HomeState, HomeIntent, HomeEffect>(HomeState()) {

    init {
        scope.launch {
            library.watchlist.collect { items ->
                setState { copy(watchlistKeys = items.map { "${it.type.apiValue}:${it.id}" }.toSet()) }
            }
        }
        scope.launch {
            history.history.collect { entries ->
                setState { copy(continueWatching = entries) }
            }
        }
        onIntent(HomeIntent.LoadHome)
    }

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.LoadHome, HomeIntent.Refresh -> loadHome()
            is HomeIntent.SelectHero -> setState { copy(heroIndex = intent.index) }
            is HomeIntent.OpenMedia -> sendEffect(HomeEffect.NavigateToDetails(intent.item))
            is HomeIntent.ToggleWatchlist -> scope.launch {
                val added = library.toggleWatchlist(intent.item)
                sendEffect(HomeEffect.ShowMessage(if (added) "Added to My List" else "Removed from My List"))
            }
            is HomeIntent.PlayPublicDomain -> scope.launch {
                val resolved = catalog.resolvePublicDomainStream(intent.source)
                sendEffect(HomeEffect.NavigateToPlayer(resolved))
            }
            is HomeIntent.ResumeHistory -> resumeFromHistory(intent.entry)
            is HomeIntent.OpenLocalFile -> sendEffect(HomeEffect.NavigateToPlayer(intent.source))
        }
    }

    private fun resumeFromHistory(entry: HistoryEntry) {
        StreamingServers.embeddedFromHistory(entry)?.let { embedded ->
            sendEffect(HomeEffect.NavigateToPlayer(embedded, 0L))
            return
        }
        val uri = entry.sourceUri
        if (uri != null) {
            val source = if (entry.mediaKey.startsWith("ia:")) {
                PlayableSource.PublicDomain(
                    sourceId = entry.mediaKey,
                    title = entry.title,
                    uri = uri,
                    identifier = entry.mediaKey.removePrefix("ia:")
                )
            } else {
                PlayableSource.LocalFile(
                    sourceId = entry.mediaKey,
                    title = entry.title,
                    uri = uri
                )
            }
            sendEffect(HomeEffect.NavigateToPlayer(source, entry.positionMs))
        } else {
            val tmdbId = entry.tmdbId ?: return
            sendEffect(
                HomeEffect.NavigateToDetails(
                    MediaItem(
                        id = tmdbId,
                        type = entry.type,
                        title = entry.title,
                        overview = "",
                        posterPath = entry.posterPath,
                        backdropPath = entry.backdropPath,
                        voteAverage = 0.0,
                        releaseDate = null
                    )
                )
            )
        }
    }

    private fun loadHome() {
        scope.launch {
            setState { copy(isLoading = true, error = null) }
            library.refreshWatchlist()
            history.refreshHistory()

            coroutineScope {
                val pdDeferred = async { catalog.publicDomainFilms() }
                val trendDeferred = async { catalog.trending("all") }
                val popMovDeferred = async { catalog.popularMovies() }
                val popTvDeferred = async { catalog.popularTv() }
                val topDeferred = async { catalog.topRatedMovies() }
                val upDeferred = async { catalog.upcomingMovies() }
                val animeDeferred = async { catalog.animeSeries() }

                val pdRes = pdDeferred.await()
                val trendRes = trendDeferred.await()
                val popMovRes = popMovDeferred.await()
                val popTvRes = popTvDeferred.await()
                val topRes = topDeferred.await()
                val upRes = upDeferred.await()
                val animeRes = animeDeferred.await()

                val trendingItems = (trendRes as? NetworkResult.Success)?.data?.items.orEmpty()
                val pdItems = (pdRes as? NetworkResult.Success)?.data.orEmpty()
                val firstFailure = listOf(trendRes, popMovRes, popTvRes)
                    .filterIsInstance<NetworkResult.Failure>()
                    .firstOrNull()

                setState {
                    copy(
                        isLoading = false,
                        featured = trendingItems.filter { !it.backdropPath.isNullOrBlank() }.take(5),
                        publicDomain = pdItems,
                        trending = trendingItems,
                        popularMovies = (popMovRes as? NetworkResult.Success)?.data?.items.orEmpty(),
                        popularTv = (popTvRes as? NetworkResult.Success)?.data?.items.orEmpty(),
                        topRated = (topRes as? NetworkResult.Success)?.data?.items.orEmpty(),
                        upcoming = (upRes as? NetworkResult.Success)?.data?.items.orEmpty(),
                        anime = (animeRes as? NetworkResult.Success)?.data?.items.orEmpty(),
                        error = if (trendingItems.isEmpty() && pdItems.isEmpty()) {
                            firstFailure?.error?.userMessage() ?: "Unable to load catalog."
                        } else null
                    )
                }
            }
        }
    }
}
