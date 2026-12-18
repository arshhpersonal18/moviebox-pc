package com.moviebox.desktop.feature.library

import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.data.CatalogRepository
import com.moviebox.desktop.data.HistoryRepository
import com.moviebox.desktop.data.LibraryRepository
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val history: HistoryRepository
) : MviViewModel<LibraryState, LibraryIntent, LibraryEffect>(LibraryState()) {

    init {
        scope.launch {
            library.watchlist.collect { items -> setState { copy(watchlist = items) } }
        }
        scope.launch {
            history.history.collect { entries -> setState { copy(history = entries) } }
        }
        onIntent(LibraryIntent.Refresh)
    }

    override fun onIntent(intent: LibraryIntent) {
        when (intent) {
            LibraryIntent.Refresh -> scope.launch {
                library.refreshWatchlist()
                history.refreshHistory()
            }
            is LibraryIntent.SelectTab -> setState { copy(activeTab = intent.tab) }
            LibraryIntent.ToggleSort -> setState { copy(sortAlphabetical = !sortAlphabetical) }
            is LibraryIntent.OpenMedia -> sendEffect(LibraryEffect.NavigateToDetails(intent.item))
            is LibraryIntent.RemoveFromWatchlist -> scope.launch {
                library.removeFromWatchlist(intent.item.type, intent.item.id)
            }
            is LibraryIntent.ResumeHistory -> openHistory(intent.entry)
            is LibraryIntent.RemoveHistory -> scope.launch {
                history.removeHistoryEntry(intent.mediaKey)
            }
            LibraryIntent.ClearHistory -> scope.launch {
                history.clearHistory()
            }
            is LibraryIntent.ScanLocalFolder -> {
                val files = catalog.scanLocalFolder(intent.folder)
                setState { copy(localFiles = files, scannedFolderPath = intent.folder.absolutePath) }
            }
            is LibraryIntent.PlayLocalFile -> sendEffect(LibraryEffect.NavigateToPlayer(intent.source))
        }
    }

    private fun openHistory(entry: HistoryEntry) {
        StreamingServers.embeddedFromHistory(entry)?.let { embedded ->
            sendEffect(LibraryEffect.NavigateToPlayer(embedded, 0L))
            return
        }
        val uri = entry.sourceUri
        if (uri != null) {
            val source = if (entry.mediaKey.startsWith("ia:")) {
                PlayableSource.PublicDomain(
                    sourceId = entry.mediaKey,
                    title = entry.title,
                    uri = uri,
                    identifier = entry.mediaKey.removePrefix("ia:")
                )
            } else {
                PlayableSource.LocalFile(
                    sourceId = entry.mediaKey,
                    title = entry.title,
                    uri = uri
                )
            }
            sendEffect(LibraryEffect.NavigateToPlayer(source, entry.positionMs))
        } else {
            val tmdbId = entry.tmdbId ?: return
            sendEffect(
                LibraryEffect.NavigateToDetails(
                    MediaItem(
                        id = tmdbId,
                        type = entry.type,
                        title = entry.title,
                        overview = "",
                        posterPath = entry.posterPath,
                        backdropPath = entry.backdropPath,
                        voteAverage = 0.0,
                        releaseDate = null
                    )
                )
            )
        }
    }
}
