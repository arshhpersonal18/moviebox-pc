package com.moviebox.desktop.feature.discover

import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.data.CatalogRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class DiscoverViewModel(
    private val catalog: CatalogRepository
) : MviViewModel<DiscoverState, DiscoverIntent, DiscoverEffect>(DiscoverState()) {

    private var activeJob: Job? = null

    init {
        onIntent(DiscoverIntent.Init)
    }

    override fun onIntent(intent: DiscoverIntent) {
        when (intent) {
            DiscoverIntent.Init -> {
                loadGenres(MediaType.MOVIE)
                loadPage(1, reset = true)
            }
            is DiscoverIntent.SelectCategory -> {
                setState { copy(category = intent.category, selectedGenreId = null) }
                when (intent.category) {
                    DiscoverCategory.MOVIES -> loadGenres(MediaType.MOVIE)
                    DiscoverCategory.TV -> loadGenres(MediaType.TV)
                    else -> setState { copy(genres = emptyList()) }
                }
                loadPage(1, reset = true)
            }
            is DiscoverIntent.SelectSort -> {
                setState { copy(sort = intent.sort) }
                loadPage(1, reset = true)
            }
            is DiscoverIntent.SelectGenre -> {
                setState { copy(selectedGenreId = intent.genreId) }
                loadPage(1, reset = true)
            }
            is DiscoverIntent.SelectYear -> {
                setState { copy(selectedYear = intent.year) }
                loadPage(1, reset = true)
            }
            is DiscoverIntent.SelectMinRating -> {
                setState { copy(minRating = intent.rating) }
                loadPage(1, reset = true)
            }
            is DiscoverIntent.SelectLanguage -> {
                setState { copy(selectedLanguage = intent.lang) }
                loadPage(1, reset = true)
            }
            DiscoverIntent.LoadNextPage -> {
                if (!state.value.isLoading && state.value.hasMore) {
                    loadPage(state.value.page + 1, reset = false)
                }
            }
            DiscoverIntent.Retry -> loadPage(1, reset = true)
            is DiscoverIntent.OpenMedia -> sendEffect(DiscoverEffect.NavigateToDetails(intent.item))
            is DiscoverIntent.PlayPublicDomain -> scope.launch {
                val resolved = catalog.resolvePublicDomainStream(intent.source)
                sendEffect(DiscoverEffect.NavigateToPlayer(resolved))
            }
        }
    }

    private fun loadGenres(type: MediaType) {
        scope.launch {
            val res = catalog.genres(type)
            if (res is NetworkResult.Success) {
                setState { copy(genres = res.data) }
            }
        }
    }

    private fun loadPage(page: Int, reset: Boolean) {
        activeJob?.cancel()
        activeJob = scope.launch {
            setState { copy(isLoading = true, error = null) }
            val s = state.value
            if (s.category == DiscoverCategory.PUBLIC_DOMAIN) {
                when (val res = catalog.publicDomainFilms(36)) {
                    is NetworkResult.Success -> setState {
                        copy(isLoading = false, publicDomainItems = res.data, hasMore = false)
                    }
                    is NetworkResult.Failure -> setState {
                        copy(isLoading = false, error = res.error.userMessage())
                    }
                }
                return@launch
            }

            val result = when (s.category) {
                DiscoverCategory.MOVIES -> catalog.discover(
                    type = MediaType.MOVIE,
                    genreId = s.selectedGenreId,
                    year = s.selectedYear,
                    minRating = s.minRating,
                    originalLanguage = s.selectedLanguage,
                    sortBy = s.sort.movieApi,
                    page = page
                )
                DiscoverCategory.TV -> catalog.discover(
                    type = MediaType.TV,
                    genreId = s.selectedGenreId,
                    year = s.selectedYear,
                    minRating = s.minRating,
                    originalLanguage = s.selectedLanguage,
                    sortBy = s.sort.tvApi,
                    page = page
                )
                DiscoverCategory.ANIME_SERIES -> catalog.animeSeries(page, s.sort.tvApi)
                DiscoverCategory.ANIME_MOVIES -> catalog.animeMovies(page, s.sort.movieApi)
                DiscoverCategory.PUBLIC_DOMAIN -> error("unreachable")
            }

            when (result) {
                is NetworkResult.Success -> setState {
                    val combined = if (reset) result.data.items else (items + result.data.items).distinctBy { "${it.type}:${it.id}" }
                    copy(
                        isLoading = false,
                        items = combined,
                        page = result.data.page,
                        hasMore = result.data.hasMore
                    )
                }
                is NetworkResult.Failure -> setState {
                    copy(isLoading = false, error = result.error.userMessage())
                }
            }
        }
    }
}
