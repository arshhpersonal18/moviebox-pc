package com.moviebox.desktop.core.model

import java.io.File

enum class MediaType(val apiValue: String, val label: String) {
    MOVIE("movie", "Film"),
    TV("tv", "Series");

    companion object {
        fun fromApi(value: String?): MediaType =
            if (value == "tv") TV else MOVIE
    }
}

data class MediaItem(
    val id: Int,
    val type: MediaType,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double,
    val releaseDate: String?,
    val genreIds: List<Int> = emptyList(),
    val originalLanguage: String? = null
) {
    val year: String?
        get() = releaseDate?.take(4)?.takeIf { it.length == 4 }
}

data class CastMember(
    val name: String,
    val character: String,
    val profilePath: String?
)

data class Season(
    val number: Int,
    val name: String,
    val episodeCount: Int
)

data class Episode(
    val id: Int,
    val number: Int,
    val name: String,
    val overview: String,
    val stillPath: String?,
    val airDate: String?
)

data class MediaDetails(
    val item: MediaItem,
    val genres: List<String>,
    val runtimeMinutes: Int?,
    val tagline: String?,
    val seasons: List<Season>,
    val cast: List<CastMember>,
    val similar: List<MediaItem>,
    val recommendations: List<MediaItem>
)

data class PaginatedResult<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int
) {
    val hasMore: Boolean get() = page < totalPages
}

/**
 * Represents an authorized, playable media source.
 * TMDB metadata alone never grants streaming rights; only explicit local,
 * public-domain, or authorized sources may populate this.
 */
sealed interface PlayableSource {
    val sourceId: String
    val title: String
    val uri: String
    val licenseLabel: String
    val attribution: String?

    data class LocalFile(
        override val sourceId: String,
        override val title: String,
        override val uri: String,
        val fileSizeBytes: Long = 0L
    ) : PlayableSource {
        override val licenseLabel: String = "Local User Media"
        override val attribution: String? = null
    }

    data class PublicDomain(
        override val sourceId: String,
        override val title: String,
        override val uri: String,
        val identifier: String,
        val year: String? = null,
        val description: String = "",
        val thumbnailUrl: String? = null,
        override val licenseLabel: String = "Public Domain · Internet Archive",
        override val attribution: String = "Courtesy of Internet Archive (archive.org)"
    ) : PlayableSource

    /**
     * Third-party web player rendered inside the desktop app's embedded Chromium view.
     */
    data class Embedded(
        override val sourceId: String,
        override val title: String,
        override val uri: String,
        val providerId: String,
        val providerName: String,
        val providerBadge: String,
        val mediaType: MediaType,
        val tmdbId: Int,
        val season: Int = 1,
        val episode: Int = 1,
        val episodeTitle: String? = null,
        val sandboxSafe: Boolean = true,
        override val licenseLabel: String = "Embedded Web Stream · $providerName",
        override val attribution: String? = "Third-party player supplied by $providerName"
    ) : PlayableSource {
        val episodeLabel: String?
            get() = if (mediaType == MediaType.TV) "S$season · E$episode" else null
    }
}

data class HistoryEntry(
    val mediaKey: String,
    val type: MediaType,
    val tmdbId: Int?,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val sourceUri: String?,
    val sourceLabel: String?,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val episodeName: String?,
    val positionMs: Long,
    val durationMs: Long,
    val lastWatchedAt: Long
) {
    val hasResumeProgress: Boolean
        get() = durationMs > 0L && positionMs > 3_000L && positionMs < (durationMs * 0.96).toLong()

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class ThemeMode(val key: String, val label: String, val subtitle: String) {
    DARK("dark", "Dark", "Cinematic #07080A"),
    LIGHT("light", "Light", "Warm editorial paper"),
    SYSTEM("system", "System", "Follow Windows theme");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultVolume: Int = 85,
    val defaultPlaybackSpeed: Float = 1.0f,
    val preferredSubtitleLanguage: String = "en",
    val preferredAudioLanguage: String = "en",
    val startFullscreenOnPlay: Boolean = false,
    val restoreWindowBounds: Boolean = true,
    val checkUpdatesOnStartup: Boolean = true,
    val defaultStreamingServerId: String = StreamingServers.DEFAULT_ID
)

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val installerUrl: String?,
    val installerSizeBytes: Long?,
    val publishedAt: String?
)

object AppVersion {
    const val NAME = "2.1.0"
    const val CODE = 210
    const val PRODUCT_NAME = "Moviebox PC"
    const val GITHUB_OWNER = "arshhpersonal18"
    const val GITHUB_REPO = "moviebox-pc"
    const val WEBSITE_URL = "https://moviebox-v2.vercel.app"
    const val REPO_URL = "https://github.com/arshhpersonal18/moviebox-pc"
}

object AppPaths {
    val baseDir: File by lazy {
        val localAppData = System.getenv("LOCALAPPDATA")
            ?: (System.getProperty("user.home") + File.separator + "AppData" + File.separator + "Local")
        File(localAppData, "Moviebox").apply { mkdirs() }
    }

    val dataDir: File by lazy {
        File(baseDir, "data").apply { mkdirs() }
    }

    val cacheDir: File by lazy {
        File(baseDir, "cache").apply { mkdirs() }
    }

    val databaseFile: File by lazy {
        File(dataDir, "moviebox.db")
    }
}
