package com.moviebox.desktop.feature.search

import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState

enum class SearchFilter(val label: String, val apiValue: String) {
    ALL("All", "multi"),
    MOVIES("Movies", "movie"),
    TV("TV Shows", "tv")
}

data class SearchState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val results: List<MediaItem> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val trending: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isSearching: Boolean = false,
    val error: String? = null
) : UiState

sealed interface SearchIntent : UiIntent {
    data class QueryChanged(val query: String) : SearchIntent
    data class SelectFilter(val filter: SearchFilter) : SearchIntent
    data object SubmitSearch : SearchIntent
    data object ClearQuery : SearchIntent
    data object ClearHistory : SearchIntent
    data object LoadNextPage : SearchIntent
    data class OpenMedia(val item: MediaItem) : SearchIntent
}

sealed interface SearchEffect : UiEffect {
    data class NavigateToDetails(val item: MediaItem) : SearchEffect
}
