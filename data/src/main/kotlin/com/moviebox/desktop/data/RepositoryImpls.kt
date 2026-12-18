package com.moviebox.desktop.data

import com.moviebox.desktop.core.database.HistoryDao
import com.moviebox.desktop.core.database.SearchHistoryDao
import com.moviebox.desktop.core.database.SettingsDao
import com.moviebox.desktop.core.database.WatchlistDao
import com.moviebox.desktop.core.model.AppReleaseInfo
import com.moviebox.desktop.core.model.AppSettings
import com.moviebox.desktop.core.model.Episode
import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaDetails
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PaginatedResult
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.core.model.ThemeMode
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.core.network.api.GitHubReleaseApi
import com.moviebox.desktop.core.network.api.InternetArchiveApi
import com.moviebox.desktop.core.network.api.TmdbApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class CatalogRepositoryImpl(
    private val tmdbApi: TmdbApi,
    private val archiveApi: InternetArchiveApi
) : CatalogRepository {

    private val supportedVideoExts = setOf("mp4", "mkv", "avi", "mov", "webm", "m4v", "ts", "flv")

    override suspend fun trending(type: String, page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.trending(type = type, page = page)

    override suspend fun popularMovies(page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.popularMovies(page)

    override suspend fun topRatedMovies(page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.topRatedMovies(page)

    override suspend fun upcomingMovies(page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.upcomingMovies(page)

    override suspend fun popularTv(page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.popularTv(page)

    override suspend fun topRatedTv(page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.topRatedTv(page)

    override suspend fun animeSeries(page: Int, sortBy: String): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.animeSeries(page, sortBy)

    override suspend fun animeMovies(page: Int, sortBy: String): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.animeMovies(page, sortBy)

    override suspend fun discover(
        type: MediaType,
        genreId: Int?,
        year: Int?,
        minRating: Double?,
        originalLanguage: String?,
        sortBy: String,
        page: Int
    ): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.discover(type, genreId, year, minRating, originalLanguage, sortBy, page)

    override suspend fun search(query: String, typeFilter: String, page: Int): NetworkResult<PaginatedResult<MediaItem>> =
        tmdbApi.search(query, typeFilter, page)

    override suspend fun genres(type: MediaType): NetworkResult<List<Pair<Int, String>>> =
        tmdbApi.genres(type)

    override suspend fun details(type: MediaType, id: Int): NetworkResult<MediaDetails> =
        tmdbApi.details(type, id)

    override suspend fun seasonEpisodes(tvId: Int, season: Int): NetworkResult<List<Episode>> =
        tmdbApi.seasonEpisodes(tvId, season)

    override suspend fun publicDomainFilms(rows: Int): NetworkResult<List<PlayableSource.PublicDomain>> =
        archiveApi.publicDomainFilms(rows)

    override suspend fun resolvePublicDomainStream(source: PlayableSource.PublicDomain): PlayableSource.PublicDomain {
        val resolvedUri = archiveApi.resolveStreamUrl(source.identifier)
        return source.copy(uri = resolvedUri)
    }

    override fun scanLocalFolder(folder: File): List<PlayableSource.LocalFile> {
        if (!folder.exists() || !folder.isDirectory) return emptyList()
        return folder.walkTopDown()
            .maxDepth(3)
            .filter { it.isFile && it.extension.lowercase() in supportedVideoExts }
            .sortedBy { it.name.lowercase() }
            .take(200)
            .map { file ->
                PlayableSource.LocalFile(
                    sourceId = "local:${file.absolutePath.hashCode()}",
                    title = file.nameWithoutExtension,
                    uri = file.absolutePath,
                    fileSizeBytes = file.length()
                )
            }
            .toList()
    }
}

class LibraryRepositoryImpl(
    private val watchlistDao: WatchlistDao
) : LibraryRepository {

    private val _watchlist = MutableStateFlow<List<MediaItem>>(emptyList())
    override val watchlist: Flow<List<MediaItem>> = _watchlist.asStateFlow()

    override suspend fun refreshWatchlist() {
        _watchlist.value = watchlistDao.getAll()
    }

    override suspend fun isInWatchlist(type: MediaType, id: Int): Boolean =
        watchlistDao.exists(type, id)

    override suspend fun toggleWatchlist(item: MediaItem): Boolean {
        val exists = watchlistDao.exists(item.type, item.id)
        if (exists) {
            watchlistDao.delete(item.type, item.id)
        } else {
            watchlistDao.upsert(item)
        }
        refreshWatchlist()
        return !exists
    }

    override suspend fun removeFromWatchlist(type: MediaType, id: Int) {
        watchlistDao.delete(type, id)
        refreshWatchlist()
    }

    override suspend fun clearWatchlist() {
        watchlistDao.clear()
        _watchlist.value = emptyList()
    }
}

class HistoryRepositoryImpl(
    private val historyDao: HistoryDao,
    private val searchHistoryDao: SearchHistoryDao
) : HistoryRepository {

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    override val history: Flow<List<HistoryEntry>> = _history.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    override val recentSearches: Flow<List<String>> = _recentSearches.asStateFlow()

    override suspend fun refreshHistory() {
        _history.value = historyDao.getAll()
        _recentSearches.value = searchHistoryDao.getRecent()
    }

    override suspend fun recordView(item: MediaItem) {
        val key = "${item.type.apiValue}:${item.id}"
        historyDao.upsertHistory(
            HistoryEntry(
                mediaKey = key,
                type = item.type,
                tmdbId = item.id,
                title = item.title,
                posterPath = item.posterPath,
                backdropPath = item.backdropPath,
                sourceUri = null,
                sourceLabel = null,
                seasonNumber = null,
                episodeNumber = null,
                episodeName = null,
                positionMs = 0L,
                durationMs = 0L,
                lastWatchedAt = System.currentTimeMillis()
            )
        )
        _history.value = historyDao.getAll()
    }

    override suspend fun recordPlayback(
        source: PlayableSource,
        type: MediaType,
        tmdbId: Int?,
        posterPath: String?,
        backdropPath: String?,
        seasonNumber: Int?,
        episodeNumber: Int?,
        episodeName: String?
    ) {
        historyDao.upsertHistory(
            HistoryEntry(
                mediaKey = source.sourceId,
                type = type,
                tmdbId = tmdbId,
                title = source.title,
                posterPath = posterPath,
                backdropPath = backdropPath,
                sourceUri = source.uri,
                sourceLabel = source.licenseLabel,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                episodeName = episodeName,
                positionMs = 0L,
                durationMs = 0L,
                lastWatchedAt = System.currentTimeMillis()
            )
        )
        _history.value = historyDao.getAll()
    }

    override suspend fun saveProgress(mediaKey: String, positionMs: Long, durationMs: Long) {
        historyDao.saveProgress(mediaKey, positionMs, durationMs)
        _history.value = historyDao.getAll()
    }

    override suspend fun getProgress(mediaKey: String): Pair<Long, Long>? =
        historyDao.getProgress(mediaKey)

    override suspend fun removeHistoryEntry(mediaKey: String) {
        historyDao.delete(mediaKey)
        _history.value = historyDao.getAll()
    }

    override suspend fun clearHistory() {
        historyDao.clear()
        _history.value = emptyList()
    }

    override suspend fun addSearchQuery(query: String) {
        searchHistoryDao.insert(query)
        _recentSearches.value = searchHistoryDao.getRecent()
    }

    override suspend fun clearSearchHistory() {
        searchHistoryDao.clear()
        _recentSearches.value = emptyList()
    }
}

class SettingsRepositoryImpl(
    private val settingsDao: SettingsDao
) : SettingsRepository {

    private val _settings = MutableStateFlow(AppSettings())
    override val settings: Flow<AppSettings> = _settings.asStateFlow()

    override suspend fun load() {
        val map = settingsDao.getAll()
        _settings.value = AppSettings(
            themeMode = ThemeMode.fromKey(map["theme_mode"]),
            defaultVolume = map["default_volume"]?.toIntOrNull()?.coerceIn(0, 100) ?: 85,
            defaultPlaybackSpeed = map["default_speed"]?.toFloatOrNull()?.coerceIn(0.25f, 2.5f) ?: 1.0f,
            preferredSubtitleLanguage = map["sub_lang"] ?: "en",
            preferredAudioLanguage = map["audio_lang"] ?: "en",
            startFullscreenOnPlay = map["start_fullscreen"]?.toBooleanStrictOrNull() ?: false,
            restoreWindowBounds = map["restore_bounds"]?.toBooleanStrictOrNull() ?: true,
            checkUpdatesOnStartup = map["check_updates"]?.toBooleanStrictOrNull() ?: true,
            defaultStreamingServerId = StreamingServers.byId(map["default_stream_server"]).id
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        settingsDao.set("theme_mode", mode.key)
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    override suspend fun setDefaultVolume(volume: Int) {
        val clamped = volume.coerceIn(0, 100)
        settingsDao.set("default_volume", clamped.toString())
        _settings.value = _settings.value.copy(defaultVolume = clamped)
    }

    override suspend fun setDefaultSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.5f)
        settingsDao.set("default_speed", clamped.toString())
        _settings.value = _settings.value.copy(defaultPlaybackSpeed = clamped)
    }

    override suspend fun setSubtitleLanguage(lang: String) {
        settingsDao.set("sub_lang", lang)
        _settings.value = _settings.value.copy(preferredSubtitleLanguage = lang)
    }

    override suspend fun setAudioLanguage(lang: String) {
        settingsDao.set("audio_lang", lang)
        _settings.value = _settings.value.copy(preferredAudioLanguage = lang)
    }

    override suspend fun setStartFullscreen(enabled: Boolean) {
        settingsDao.set("start_fullscreen", enabled.toString())
        _settings.value = _settings.value.copy(startFullscreenOnPlay = enabled)
    }

    override suspend fun setRestoreWindowBounds(enabled: Boolean) {
        settingsDao.set("restore_bounds", enabled.toString())
        _settings.value = _settings.value.copy(restoreWindowBounds = enabled)
    }

    override suspend fun setCheckUpdatesOnStartup(enabled: Boolean) {
        settingsDao.set("check_updates", enabled.toString())
        _settings.value = _settings.value.copy(checkUpdatesOnStartup = enabled)
    }

    override suspend fun saveWindowBounds(x: Int, y: Int, width: Int, height: Int, maximized: Boolean) {
        settingsDao.set("win_x", x.toString())
        settingsDao.set("win_y", y.toString())
        settingsDao.set("win_w", width.toString())
        settingsDao.set("win_h", height.toString())
        settingsDao.set("win_max", maximized.toString())
    }

    override suspend fun getWindowBounds(): WindowBounds? {
        val map = settingsDao.getAll()
        val x = map["win_x"]?.toIntOrNull() ?: return null
        val y = map["win_y"]?.toIntOrNull() ?: return null
        val w = map["win_w"]?.toIntOrNull()?.coerceAtLeast(960) ?: return null
        val h = map["win_h"]?.toIntOrNull()?.coerceAtLeast(640) ?: return null
        val max = map["win_max"]?.toBooleanStrictOrNull() ?: false
        return WindowBounds(x, y, w, h, max)
    }

    override suspend fun setDefaultStreamingServer(serverId: String) {
        val server = StreamingServers.byId(serverId)
        settingsDao.set("default_stream_server", server.id)
        _settings.value = _settings.value.copy(defaultStreamingServerId = server.id)
    }
}

class UpdateRepositoryImpl(
    private val releaseApi: GitHubReleaseApi
) : UpdateRepository {
    override suspend fun checkLatestRelease(): NetworkResult<AppReleaseInfo> =
        releaseApi.latestRelease()
}
