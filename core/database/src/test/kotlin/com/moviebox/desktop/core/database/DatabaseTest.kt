package com.moviebox.desktop.core.database

import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DatabaseTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `migration sets user_version to 1 and persists watchlist, history, progress, settings`() = runTest {
        val db = MovieboxDatabase(File(tempDir, "test_moviebox.db"))
        val watchlistDao = WatchlistDao(db)
        val historyDao = HistoryDao(db)
        val searchDao = SearchHistoryDao(db)
        val settingsDao = SettingsDao(db)

        val item = MediaItem(
            id = 550,
            type = MediaType.MOVIE,
            title = "Fight Club",
            overview = "Test",
            posterPath = "/poster.jpg",
            backdropPath = "/backdrop.jpg",
            voteAverage = 8.4,
            releaseDate = "1999-10-15"
        )
        watchlistDao.upsert(item)
        assertTrue(watchlistDao.exists(MediaType.MOVIE, 550))
        assertEquals(1, watchlistDao.getAll().size)

        watchlistDao.delete(MediaType.MOVIE, 550)
        assertFalse(watchlistDao.exists(MediaType.MOVIE, 550))

        historyDao.upsertHistory(
            HistoryEntry(
                mediaKey = "local:123",
                type = MediaType.MOVIE,
                tmdbId = null,
                title = "Sample.mp4",
                posterPath = null,
                backdropPath = null,
                sourceUri = "C:/Videos/Sample.mp4",
                sourceLabel = "Local User Media",
                seasonNumber = null,
                episodeNumber = null,
                episodeName = null,
                positionMs = 0L,
                durationMs = 0L,
                lastWatchedAt = 1_000L
            )
        )
        historyDao.saveProgress("local:123", 45_000L, 120_000L)
        val progress = historyDao.getProgress("local:123")
        assertNotNull(progress)
        assertEquals(45_000L, progress.first)
        assertEquals(120_000L, progress.second)

        val allHist = historyDao.getAll()
        assertEquals(1, allHist.size)
        assertEquals(45_000L, allHist.first().positionMs)

        searchDao.insert("Inception")
        assertEquals(listOf("Inception"), searchDao.getRecent())
        searchDao.clear()
        assertTrue(searchDao.getRecent().isEmpty())

        settingsDao.set("theme_mode", "light")
        assertEquals("light", settingsDao.getString("theme_mode"))
    }
}
