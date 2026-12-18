package com.moviebox.desktop.core.database

import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType

class WatchlistDao(private val db: MovieboxDatabase) {

    suspend fun getAll(): List<MediaItem> = db.withConnection { conn ->
        val sql = """
            SELECT tmdb_id, media_type, title, poster_path, backdrop_path, vote_average, release_date
            FROM WatchlistEntity
            ORDER BY added_at DESC
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        add(
                            MediaItem(
                                id = rs.getInt("tmdb_id"),
                                type = MediaType.fromApi(rs.getString("media_type")),
                                title = rs.getString("title"),
                                overview = "",
                                posterPath = rs.getString("poster_path"),
                                backdropPath = rs.getString("backdrop_path"),
                                voteAverage = rs.getDouble("vote_average"),
                                releaseDate = rs.getString("release_date")
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun exists(type: MediaType, id: Int): Boolean = db.withConnection { conn ->
        val key = "${type.apiValue}:$id"
        conn.prepareStatement("SELECT 1 FROM WatchlistEntity WHERE media_key = ? LIMIT 1").use { ps ->
            ps.setString(1, key)
            ps.executeQuery().use { it.next() }
        }
    }

    suspend fun upsert(item: MediaItem) = db.transaction { conn ->
        val key = "${item.type.apiValue}:${item.id}"
        val sql = """
            INSERT INTO WatchlistEntity (media_key, tmdb_id, media_type, title, poster_path, backdrop_path, vote_average, release_date, added_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(media_key) DO UPDATE SET
                title = excluded.title,
                poster_path = excluded.poster_path,
                backdrop_path = excluded.backdrop_path,
                vote_average = excluded.vote_average,
                release_date = excluded.release_date
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setString(1, key)
            ps.setInt(2, item.id)
            ps.setString(3, item.type.apiValue)
            ps.setString(4, item.title)
            ps.setString(5, item.posterPath)
            ps.setString(6, item.backdropPath)
            ps.setDouble(7, item.voteAverage)
            ps.setString(8, item.releaseDate)
            ps.setLong(9, System.currentTimeMillis())
            ps.executeUpdate()
        }
    }

    suspend fun delete(type: MediaType, id: Int) = db.transaction { conn ->
        val key = "${type.apiValue}:$id"
        conn.prepareStatement("DELETE FROM WatchlistEntity WHERE media_key = ?").use { ps ->
            ps.setString(1, key)
            ps.executeUpdate()
        }
    }

    suspend fun clear() = db.transaction { conn ->
        conn.createStatement().use { it.execute("DELETE FROM WatchlistEntity") }
    }
}

class HistoryDao(private val db: MovieboxDatabase) {

    suspend fun getAll(limit: Int = 50): List<HistoryEntry> = db.withConnection { conn ->
        val sql = """
            SELECT h.media_key, h.media_type, h.tmdb_id, h.title, h.poster_path, h.backdrop_path,
                   h.source_uri, h.source_label, h.season_number, h.episode_number, h.episode_name,
                   h.last_watched_at,
                   COALESCE(p.position_ms, 0) AS position_ms,
                   COALESCE(p.duration_ms, 0) AS duration_ms
            FROM HistoryEntity h
            LEFT JOIN PlaybackProgressEntity p ON h.media_key = p.media_key
            ORDER BY h.last_watched_at DESC
            LIMIT ?
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setInt(1, limit)
            ps.executeQuery().use { rs ->
                buildList {
                    while (rs.next()) {
                        val tmdbIdRaw = rs.getInt("tmdb_id")
                        val tmdbId = if (rs.wasNull()) null else tmdbIdRaw
                        val seasonRaw = rs.getInt("season_number")
                        val season = if (rs.wasNull()) null else seasonRaw
                        val epRaw = rs.getInt("episode_number")
                        val ep = if (rs.wasNull()) null else epRaw
                        add(
                            HistoryEntry(
                                mediaKey = rs.getString("media_key"),
                                type = MediaType.fromApi(rs.getString("media_type")),
                                tmdbId = tmdbId,
                                title = rs.getString("title"),
                                posterPath = rs.getString("poster_path"),
                                backdropPath = rs.getString("backdrop_path"),
                                sourceUri = rs.getString("source_uri"),
                                sourceLabel = rs.getString("source_label"),
                                seasonNumber = season,
                                episodeNumber = ep,
                                episodeName = rs.getString("episode_name"),
                                positionMs = rs.getLong("position_ms"),
                                durationMs = rs.getLong("duration_ms"),
                                lastWatchedAt = rs.getLong("last_watched_at")
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun upsertHistory(entry: HistoryEntry) = db.transaction { conn ->
        val sql = """
            INSERT INTO HistoryEntity (
                media_key, media_type, tmdb_id, title, poster_path, backdrop_path,
                source_uri, source_label, season_number, episode_number, episode_name, last_watched_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(media_key) DO UPDATE SET
                title = excluded.title,
                poster_path = COALESCE(excluded.poster_path, HistoryEntity.poster_path),
                backdrop_path = COALESCE(excluded.backdrop_path, HistoryEntity.backdrop_path),
                source_uri = COALESCE(excluded.source_uri, HistoryEntity.source_uri),
                source_label = COALESCE(excluded.source_label, HistoryEntity.source_label),
                season_number = COALESCE(excluded.season_number, HistoryEntity.season_number),
                episode_number = COALESCE(excluded.episode_number, HistoryEntity.episode_number),
                episode_name = COALESCE(excluded.episode_name, HistoryEntity.episode_name),
                last_watched_at = excluded.last_watched_at
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setString(1, entry.mediaKey)
            ps.setString(2, entry.type.apiValue)
            entry.tmdbId?.let { ps.setInt(3, it) } ?: ps.setNull(3, java.sql.Types.INTEGER)
            ps.setString(4, entry.title)
            ps.setString(5, entry.posterPath)
            ps.setString(6, entry.backdropPath)
            ps.setString(7, entry.sourceUri)
            ps.setString(8, entry.sourceLabel)
            entry.seasonNumber?.let { ps.setInt(9, it) } ?: ps.setNull(9, java.sql.Types.INTEGER)
            entry.episodeNumber?.let { ps.setInt(10, it) } ?: ps.setNull(10, java.sql.Types.INTEGER)
            ps.setString(11, entry.episodeName)
            ps.setLong(12, entry.lastWatchedAt)
            ps.executeUpdate()
        }
    }

    suspend fun saveProgress(mediaKey: String, positionMs: Long, durationMs: Long) = db.transaction { conn ->
        if (durationMs <= 0L || positionMs < 0L) return@transaction
        val sql = """
            INSERT INTO PlaybackProgressEntity (media_key, position_ms, duration_ms, updated_at)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(media_key) DO UPDATE SET
                position_ms = excluded.position_ms,
                duration_ms = excluded.duration_ms,
                updated_at = excluded.updated_at
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setString(1, mediaKey)
            ps.setLong(2, positionMs)
            ps.setLong(3, durationMs)
            ps.setLong(4, System.currentTimeMillis())
            ps.executeUpdate()
        }
    }

    suspend fun getProgress(mediaKey: String): Pair<Long, Long>? = db.withConnection { conn ->
        conn.prepareStatement("SELECT position_ms, duration_ms FROM PlaybackProgressEntity WHERE media_key = ?").use { ps ->
            ps.setString(1, mediaKey)
            ps.executeQuery().use { rs ->
                if (rs.next()) rs.getLong("position_ms") to rs.getLong("duration_ms") else null
            }
        }
    }

    suspend fun delete(mediaKey: String) = db.transaction { conn ->
        conn.prepareStatement("DELETE FROM HistoryEntity WHERE media_key = ?").use { ps ->
            ps.setString(1, mediaKey)
            ps.executeUpdate()
        }
        conn.prepareStatement("DELETE FROM PlaybackProgressEntity WHERE media_key = ?").use { ps ->
            ps.setString(1, mediaKey)
            ps.executeUpdate()
        }
    }

    suspend fun clear() = db.transaction { conn ->
        conn.createStatement().use {
            it.execute("DELETE FROM HistoryEntity")
            it.execute("DELETE FROM PlaybackProgressEntity")
        }
    }
}

class SearchHistoryDao(private val db: MovieboxDatabase) {

    suspend fun getRecent(limit: Int = 10): List<String> = db.withConnection { conn ->
        conn.prepareStatement("SELECT query FROM SearchHistoryEntity ORDER BY searched_at DESC LIMIT ?").use { ps ->
            ps.setInt(1, limit)
            ps.executeQuery().use { rs ->
                buildList { while (rs.next()) add(rs.getString("query")) }
            }
        }
    }

    suspend fun insert(query: String) = db.transaction { conn ->
        val trimmed = query.trim()
        if (trimmed.length < 2) return@transaction
        val sql = """
            INSERT INTO SearchHistoryEntity (query, searched_at) VALUES (?, ?)
            ON CONFLICT(query) DO UPDATE SET searched_at = excluded.searched_at
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setString(1, trimmed)
            ps.setLong(2, System.currentTimeMillis())
            ps.executeUpdate()
        }
    }

    suspend fun clear() = db.transaction { conn ->
        conn.createStatement().use { it.execute("DELETE FROM SearchHistoryEntity") }
    }
}

class SettingsDao(private val db: MovieboxDatabase) {

    suspend fun getAll(): Map<String, String> = db.withConnection { conn ->
        conn.createStatement().use { st ->
            st.executeQuery("SELECT key, value FROM SettingsEntity").use { rs ->
                buildMap {
                    while (rs.next()) put(rs.getString("key"), rs.getString("value"))
                }
            }
        }
    }

    suspend fun getString(key: String): String? = db.withConnection { conn ->
        conn.prepareStatement("SELECT value FROM SettingsEntity WHERE key = ?").use { ps ->
            ps.setString(1, key)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getString("value") else null }
        }
    }

    suspend fun set(key: String, value: String) = db.transaction { conn ->
        val sql = """
            INSERT INTO SettingsEntity (key, value) VALUES (?, ?)
            ON CONFLICT(key) DO UPDATE SET value = excluded.value
        """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            ps.setString(1, key)
            ps.setString(2, value)
            ps.executeUpdate()
        }
    }
}
