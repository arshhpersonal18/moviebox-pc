package com.moviebox.desktop.feature.home

import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState

data class HomeState(
    val isLoading: Boolean = true,
    val featured: List<MediaItem> = emptyList(),
    val heroIndex: Int = 0,
    val continueWatching: List<HistoryEntry> = emptyList(),
    val publicDomain: List<PlayableSource.PublicDomain> = emptyList(),
    val trending: List<MediaItem> = emptyList(),
    val popularMovies: List<MediaItem> = emptyList(),
    val popularTv: List<MediaItem> = emptyList(),
    val topRated: List<MediaItem> = emptyList(),
    val upcoming: List<MediaItem> = emptyList(),
    val anime: List<MediaItem> = emptyList(),
    val watchlistKeys: Set<String> = emptySet(),
    val error: String? = null
) : UiState

sealed interface HomeIntent : UiIntent {
    data object LoadHome : HomeIntent
    data object Refresh : HomeIntent
    data class SelectHero(val index: Int) : HomeIntent
    data class OpenMedia(val item: MediaItem) : HomeIntent
    data class ToggleWatchlist(val item: MediaItem) : HomeIntent
    data class PlayPublicDomain(val source: PlayableSource.PublicDomain) : HomeIntent
    data class ResumeHistory(val entry: HistoryEntry) : HomeIntent
    data class OpenLocalFile(val source: PlayableSource.LocalFile) : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    data class NavigateToDetails(val item: MediaItem) : HomeEffect
    data class NavigateToPlayer(val source: PlayableSource, val resumeMs: Long = 0L) : HomeEffect
    data class ShowMessage(val message: String) : HomeEffect
}
