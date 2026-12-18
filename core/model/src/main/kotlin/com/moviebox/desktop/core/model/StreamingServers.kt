package com.moviebox.desktop.core.model

data class StreamingServer(
    val id: String,
    val name: String,
    val badge: String,
    val sandboxSafe: Boolean,
    val movieUrl: (Int) -> String,
    val tvUrl: (Int, Int, Int) -> String
)

/**
 * Web-player providers mirrored from the Moviebox website's `js/servers.js`.
 * These are public embed endpoints; availability varies by region and title.
 */
object StreamingServers {
    const val DEFAULT_ID = "vidlink"

    val ALL: List<StreamingServer> = listOf(
        StreamingServer(
            id = "vidlink",
            name = "VidLink HD",
            badge = "Fast · 4K",
            sandboxSafe = true,
            movieUrl = { id -> "https://vidlink.pro/movie/$id" },
            tvUrl = { id, s, e -> "https://vidlink.pro/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "vidsrc_to",
            name = "VidSrc.to",
            badge = "Multi-Sub",
            sandboxSafe = true,
            movieUrl = { id -> "https://vidsrc.to/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://vidsrc.to/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "vidrift",
            name = "VidRift",
            badge = "HD",
            sandboxSafe = true,
            movieUrl = { id -> "https://embed.vidrift.net/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://embed.vidrift.net/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "embedwave",
            name = "EmbedWave",
            badge = "HD",
            sandboxSafe = true,
            movieUrl = { id -> "https://embedwave.cc/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://embedwave.cc/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "vidsrc_pm",
            name = "VidPrime",
            badge = "Mirror",
            sandboxSafe = true,
            movieUrl = { id -> "https://vidsrc.pm/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://vidsrc.pm/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "vidsrc_xyz",
            name = "VidSrc.xyz",
            badge = "Stable",
            sandboxSafe = true,
            movieUrl = { id -> "https://vidsrc.xyz/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://vidsrc.xyz/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "vidapi",
            name = "VidAPI",
            badge = "Fast",
            sandboxSafe = true,
            movieUrl = { id -> "https://vidapi.xyz/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://vidapi.xyz/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "autoembed",
            name = "AutoEmbed",
            badge = "Multi-Src",
            sandboxSafe = true,
            movieUrl = { id -> "https://player.autoembed.cc/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://player.autoembed.cc/embed/tv/$id/$s/$e" }
        ),
        StreamingServer(
            id = "multiembed",
            name = "MultiEmbed",
            badge = "Backup",
            sandboxSafe = false,
            movieUrl = { id -> "https://multiembed.mov/?video_id=$id&tmdb=1" },
            tvUrl = { id, s, e -> "https://multiembed.mov/?video_id=$id&tmdb=1&s=$s&e=$e" }
        ),
        StreamingServer(
            id = "twoembed",
            name = "2Embed",
            badge = "Backup",
            sandboxSafe = false,
            movieUrl = { id -> "https://www.2embed.cc/embed/$id" },
            tvUrl = { id, s, e -> "https://www.2embed.cc/embedtv/$id&s=$s&e=$e" }
        ),
        StreamingServer(
            id = "moviesapi",
            name = "MoviesAPI",
            badge = "Alt",
            sandboxSafe = true,
            movieUrl = { id -> "https://moviesapi.club/movie/$id" },
            tvUrl = { id, s, e -> "https://moviesapi.club/tv/$id-$s-$e" }
        ),
        StreamingServer(
            id = "nontongo",
            name = "Nontongo",
            badge = "Alt",
            sandboxSafe = false,
            movieUrl = { id -> "https://www.nontongo.win/embed/movie/$id" },
            tvUrl = { id, s, e -> "https://www.nontongo.win/embed/tv/$id/$s/$e" }
        )
    )

    fun byId(id: String?): StreamingServer =
        ALL.firstOrNull { it.id == id } ?: ALL.first()

    fun buildUrl(serverId: String?, type: MediaType, tmdbId: Int, season: Int = 1, episode: Int = 1): String {
        val server = byId(serverId)
        return if (type == MediaType.TV) {
            server.tvUrl(tmdbId, season.coerceAtLeast(1), episode.coerceAtLeast(1))
        } else {
            server.movieUrl(tmdbId)
        }
    }

    fun sourceId(serverId: String?, type: MediaType, tmdbId: Int, season: Int = 1, episode: Int = 1): String {
        val server = byId(serverId)
        val s = if (type == MediaType.TV) season.coerceAtLeast(1) else 0
        val e = if (type == MediaType.TV) episode.coerceAtLeast(1) else 0
        return "stream:${server.id}:${type.apiValue}:$tmdbId:$s:$e"
    }

    fun embed(
        serverId: String?,
        type: MediaType,
        tmdbId: Int,
        title: String,
        season: Int = 1,
        episode: Int = 1,
        episodeTitle: String? = null
    ): PlayableSource.Embedded {
        val server = byId(serverId)
        val s = if (type == MediaType.TV) season.coerceAtLeast(1) else 1
        val e = if (type == MediaType.TV) episode.coerceAtLeast(1) else 1
        return PlayableSource.Embedded(
            sourceId = sourceId(server.id, type, tmdbId, s, e),
            title = title,
            uri = buildUrl(server.id, type, tmdbId, s, e),
            providerId = server.id,
            providerName = server.name,
            providerBadge = server.badge,
            mediaType = type,
            tmdbId = tmdbId,
            season = s,
            episode = e,
            episodeTitle = episodeTitle,
            sandboxSafe = server.sandboxSafe
        )
    }

    fun embeddedFromHistory(entry: HistoryEntry): PlayableSource.Embedded? {
        if (!entry.mediaKey.startsWith("stream:")) return null
        val parts = entry.mediaKey.split(':')
        if (parts.size < 6) return null
        val providerId = parts[1]
        val type = MediaType.fromApi(parts[2])
        val tmdbId = parts[3].toIntOrNull() ?: return null
        val season = entry.seasonNumber ?: parts[4].toIntOrNull() ?: 1
        val episode = entry.episodeNumber ?: parts[5].toIntOrNull() ?: 1
        return embed(
            serverId = providerId,
            type = type,
            tmdbId = tmdbId,
            title = entry.title,
            season = season,
            episode = episode,
            episodeTitle = entry.episodeName
        ).copy(sourceId = entry.mediaKey, uri = entry.sourceUri ?: buildUrl(providerId, type, tmdbId, season, episode))
    }
}
