package com.moviebox.desktop.feature.library

import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState
import java.io.File

enum class LibraryTab(val label: String) {
    WATCHLIST("My Watchlist"),
    CONTINUE_WATCHING("Continue Watching"),
    HISTORY("Viewing History"),
    LOCAL_MEDIA("Local Media")
}

data class LibraryState(
    val activeTab: LibraryTab = LibraryTab.WATCHLIST,
    val watchlist: List<MediaItem> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val localFiles: List<PlayableSource.LocalFile> = emptyList(),
    val scannedFolderPath: String? = null,
    val sortAlphabetical: Boolean = false
) : UiState

sealed interface LibraryIntent : UiIntent {
    data object Refresh : LibraryIntent
    data class SelectTab(val tab: LibraryTab) : LibraryIntent
    data object ToggleSort : LibraryIntent
    data class OpenMedia(val item: MediaItem) : LibraryIntent
    data class RemoveFromWatchlist(val item: MediaItem) : LibraryIntent
    data class ResumeHistory(val entry: HistoryEntry) : LibraryIntent
    data class RemoveHistory(val mediaKey: String) : LibraryIntent
    data object ClearHistory : LibraryIntent
    data class ScanLocalFolder(val folder: File) : LibraryIntent
    data class PlayLocalFile(val source: PlayableSource.LocalFile) : LibraryIntent
}

sealed interface LibraryEffect : UiEffect {
    data class NavigateToDetails(val item: MediaItem) : LibraryEffect
    data class NavigateToPlayer(val source: PlayableSource, val resumeMs: Long = 0L) : LibraryEffect
}
