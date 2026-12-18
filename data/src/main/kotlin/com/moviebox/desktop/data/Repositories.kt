package com.moviebox.desktop.data

import com.moviebox.desktop.core.model.AppReleaseInfo
import com.moviebox.desktop.core.model.AppSettings
import com.moviebox.desktop.core.model.Episode
import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaDetails
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PaginatedResult
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.ThemeMode
import com.moviebox.desktop.core.network.NetworkResult
import kotlinx.coroutines.flow.Flow
import java.io.File

interface CatalogRepository {
    suspend fun trending(type: String = "all", page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun popularMovies(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun topRatedMovies(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun upcomingMovies(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun popularTv(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun topRatedTv(page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun animeSeries(page: Int = 1, sortBy: String = "popularity.desc"): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun animeMovies(page: Int = 1, sortBy: String = "popularity.desc"): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun discover(
        type: MediaType,
        genreId: Int? = null,
        year: Int? = null,
        minRating: Double? = null,
        originalLanguage: String? = null,
        sortBy: String = "popularity.desc",
        page: Int = 1
    ): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun search(query: String, typeFilter: String = "multi", page: Int = 1): NetworkResult<PaginatedResult<MediaItem>>
    suspend fun genres(type: MediaType): NetworkResult<List<Pair<Int, String>>>
    suspend fun details(type: MediaType, id: Int): NetworkResult<MediaDetails>
    suspend fun seasonEpisodes(tvId: Int, season: Int): NetworkResult<List<Episode>>
    suspend fun publicDomainFilms(rows: Int = 18): NetworkResult<List<PlayableSource.PublicDomain>>
    suspend fun resolvePublicDomainStream(source: PlayableSource.PublicDomain): PlayableSource.PublicDomain
    fun scanLocalFolder(folder: File): List<PlayableSource.LocalFile>
}

interface LibraryRepository {
    val watchlist: Flow<List<MediaItem>>
    suspend fun refreshWatchlist()
    suspend fun isInWatchlist(type: MediaType, id: Int): Boolean
    suspend fun toggleWatchlist(item: MediaItem): Boolean
    suspend fun removeFromWatchlist(type: MediaType, id: Int)
    suspend fun clearWatchlist()
}

interface HistoryRepository {
    val history: Flow<List<HistoryEntry>>
    val recentSearches: Flow<List<String>>
    suspend fun refreshHistory()
    suspend fun recordView(item: MediaItem)
    suspend fun recordPlayback(
        source: PlayableSource,
        type: MediaType = MediaType.MOVIE,
        tmdbId: Int? = null,
        posterPath: String? = null,
        backdropPath: String? = null,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeName: String? = null
    )
    suspend fun saveProgress(mediaKey: String, positionMs: Long, durationMs: Long)
    suspend fun getProgress(mediaKey: String): Pair<Long, Long>?
    suspend fun removeHistoryEntry(mediaKey: String)
    suspend fun clearHistory()
    suspend fun addSearchQuery(query: String)
    suspend fun clearSearchHistory()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun load()
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDefaultVolume(volume: Int)
    suspend fun setDefaultSpeed(speed: Float)
    suspend fun setSubtitleLanguage(lang: String)
    suspend fun setAudioLanguage(lang: String)
    suspend fun setStartFullscreen(enabled: Boolean)
    suspend fun setRestoreWindowBounds(enabled: Boolean)
    suspend fun setCheckUpdatesOnStartup(enabled: Boolean)
    suspend fun saveWindowBounds(x: Int, y: Int, width: Int, height: Int, maximized: Boolean)
    suspend fun getWindowBounds(): WindowBounds?
    suspend fun getTmdbApiKey(): String?
    suspend fun setTmdbApiKey(key: String)
}

data class WindowBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val maximized: Boolean
)

interface UpdateRepository {
    suspend fun checkLatestRelease(): NetworkResult<AppReleaseInfo>
}
