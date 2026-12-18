package com.moviebox.desktop.feature.discover

import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState

enum class DiscoverCategory(val label: String) {
    MOVIES("Movies"),
    TV("TV Shows"),
    ANIME_SERIES("Anime Series"),
    ANIME_MOVIES("Anime Films"),
    PUBLIC_DOMAIN("Public Domain")
}

enum class DiscoverSort(val label: String, val movieApi: String, val tvApi: String) {
    POPULAR("Popular", "popularity.desc", "popularity.desc"),
    TOP_RATED("Top Rated", "vote_average.desc", "vote_average.desc"),
    NEWEST("Newest", "primary_release_date.desc", "first_air_date.desc")
}

data class DiscoverState(
    val category: DiscoverCategory = DiscoverCategory.MOVIES,
    val sort: DiscoverSort = DiscoverSort.POPULAR,
    val genres: List<Pair<Int, String>> = emptyList(),
    val selectedGenreId: Int? = null,
    val selectedYear: Int? = null,
    val minRating: Double? = null,
    val selectedLanguage: String? = null,
    val items: List<MediaItem> = emptyList(),
    val publicDomainItems: List<PlayableSource.PublicDomain> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null
) : UiState

sealed interface DiscoverIntent : UiIntent {
    data object Init : DiscoverIntent
    data class SelectCategory(val category: DiscoverCategory) : DiscoverIntent
    data class SelectSort(val sort: DiscoverSort) : DiscoverIntent
    data class SelectGenre(val genreId: Int?) : DiscoverIntent
    data class SelectYear(val year: Int?) : DiscoverIntent
    data class SelectMinRating(val rating: Double?) : DiscoverIntent
    data class SelectLanguage(val lang: String?) : DiscoverIntent
    data object LoadNextPage : DiscoverIntent
    data object Retry : DiscoverIntent
    data class OpenMedia(val item: MediaItem) : DiscoverIntent
    data class PlayPublicDomain(val source: PlayableSource.PublicDomain) : DiscoverIntent
}

sealed interface DiscoverEffect : UiEffect {
    data class NavigateToDetails(val item: MediaItem) : DiscoverEffect
    data class NavigateToPlayer(val source: PlayableSource) : DiscoverEffect
}
