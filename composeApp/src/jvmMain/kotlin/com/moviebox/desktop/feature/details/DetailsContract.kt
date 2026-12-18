package com.moviebox.desktop.feature.details

import com.moviebox.desktop.core.model.Episode
import com.moviebox.desktop.core.model.MediaDetails
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState

data class DetailsState(
    val isLoading: Boolean = true,
    val details: MediaDetails? = null,
    val isInWatchlist: Boolean = false,
    val selectedSeason: Int = 1,
    val episodes: List<Episode> = emptyList(),
    val episodesLoading: Boolean = false,
    val selectedServerId: String = "vidlink",
    val error: String? = null
) : UiState

sealed interface DetailsIntent : UiIntent {
    data class Load(val type: MediaType, val id: Int) : DetailsIntent
    data object ToggleWatchlist : DetailsIntent
    data class SelectSeason(val seasonNumber: Int) : DetailsIntent
    data class SelectServer(val serverId: String) : DetailsIntent
    data class PlayEmbedded(val episode: Episode? = null) : DetailsIntent
    data class OpenSimilar(val item: MediaItem) : DetailsIntent
    data class PlayLocalSource(val source: PlayableSource.LocalFile) : DetailsIntent
}

sealed interface DetailsEffect : UiEffect {
    data class NavigateToDetails(val item: MediaItem) : DetailsEffect
    data class NavigateToPlayer(val source: PlayableSource, val linkedItem: MediaItem?) : DetailsEffect
    data class ShowMessage(val message: String) : DetailsEffect
}
