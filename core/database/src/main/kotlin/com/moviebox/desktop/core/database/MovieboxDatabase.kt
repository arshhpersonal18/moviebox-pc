package com.moviebox.desktop.core.database

import com.moviebox.desktop.core.model.AppPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

class MovieboxDatabase(
    private val dbFile: File = AppPaths.databaseFile
) {
    private val lock = Any()

    init {
        dbFile.parentFile?.mkdirs()
        migrate()
    }

    fun openConnection(): Connection {
        val conn = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")
        conn.createStatement().use { st ->
            st.execute("PRAGMA journal_mode=WAL;")
            st.execute("PRAGMA foreign_keys=ON;")
            st.execute("PRAGMA busy_timeout=5000;")
        }
        return conn
    }

    suspend fun <T> withConnection(block: (Connection) -> T): T = withContext(Dispatchers.IO) {
        synchronized(lock) {
            openConnection().use { conn -> block(conn) }
        }
    }

    suspend fun <T> transaction(block: (Connection) -> T): T = withConnection { conn ->
        val prevAutoCommit = conn.autoCommit
        conn.autoCommit = false
        try {
            val result = block(conn)
            conn.commit()
            result
        } catch (e: Throwable) {
            runCatching { conn.rollback() }
            throw e
        } finally {
            conn.autoCommit = prevAutoCommit
        }
    }

    private fun migrate() {
        synchronized(lock) {
            openConnection().use { conn ->
                val currentVersion = conn.createStatement().use { st ->
                    st.executeQuery("PRAGMA user_version;").use { rs ->
                        if (rs.next()) rs.getInt(1) else 0
                    }
                }
                if (currentVersion < 1) {
                    applyMigrationV1(conn)
                }
            }
        }
    }

    private fun applyMigrationV1(conn: Connection) {
        conn.autoCommit = false
        try {
            conn.createStatement().use { st ->
                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS MediaEntity (
                        media_key TEXT PRIMARY KEY,
                        tmdb_id INTEGER NOT NULL,
                        media_type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        overview TEXT NOT NULL DEFAULT '',
                        poster_path TEXT,
                        backdrop_path TEXT,
                        vote_average REAL NOT NULL DEFAULT 0.0,
                        release_date TEXT,
                        updated_at INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS WatchlistEntity (
                        media_key TEXT PRIMARY KEY,
                        tmdb_id INTEGER NOT NULL,
                        media_type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        poster_path TEXT,
                        backdrop_path TEXT,
                        vote_average REAL NOT NULL DEFAULT 0.0,
                        release_date TEXT,
                        added_at INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                st.execute("CREATE INDEX IF NOT EXISTS idx_watchlist_added ON WatchlistEntity(added_at DESC);")

                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS HistoryEntity (
                        media_key TEXT PRIMARY KEY,
                        media_type TEXT NOT NULL,
                        tmdb_id INTEGER,
                        title TEXT NOT NULL,
                        poster_path TEXT,
                        backdrop_path TEXT,
                        source_uri TEXT,
                        source_label TEXT,
                        season_number INTEGER,
                        episode_number INTEGER,
                        episode_name TEXT,
                        last_watched_at INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                st.execute("CREATE INDEX IF NOT EXISTS idx_history_watched ON HistoryEntity(last_watched_at DESC);")

                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS PlaybackProgressEntity (
                        media_key TEXT PRIMARY KEY,
                        position_ms INTEGER NOT NULL DEFAULT 0,
                        duration_ms INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL
                    );
                    """.trimIndent()
                )

                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS SearchHistoryEntity (
                        query TEXT PRIMARY KEY,
                        searched_at INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                st.execute("CREATE INDEX IF NOT EXISTS idx_search_time ON SearchHistoryEntity(searched_at DESC);")

                st.execute(
                    """
                    CREATE TABLE IF NOT EXISTS SettingsEntity (
                        key TEXT PRIMARY KEY,
                        value TEXT NOT NULL
                    );
                    """.trimIndent()
                )

                st.execute("PRAGMA user_version = 1;")
            }
            conn.commit()
        } catch (e: Throwable) {
            runCatching { conn.rollback() }
            throw e
        } finally {
            conn.autoCommit = true
        }
    }
}
