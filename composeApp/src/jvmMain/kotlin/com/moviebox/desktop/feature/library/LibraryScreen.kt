package com.moviebox.desktop.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.DesktopLandscapeCard
import com.moviebox.desktop.core.designsystem.DesktopPosterCard
import com.moviebox.desktop.core.designsystem.EmptyStatePanel
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.network.api.TmdbImageUrls

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenDetails: (MediaItem) -> Unit,
    onPlaySource: (PlayableSource, Long) -> Unit,
    onPickLocalFolder: () -> Unit,
    onPickLocalVideo: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val c = MovieboxTheme.colors
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is LibraryEffect.NavigateToDetails -> onOpenDetails(eff.item)
                is LibraryEffect.NavigateToPlayer -> onPlaySource(eff.source, eff.resumeMs)
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = c.surfaceHigh,
            title = { Text("Clear viewing history?", color = c.paper) },
            text = { Text("This removes all viewing history and saved resume positions from this PC.", color = c.dim) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onIntent(LibraryIntent.ClearHistory)
                    confirmClear = false
                }) { Text("Clear", color = c.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = c.cyan) }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("My Library", style = MaterialTheme.typography.displayLarge, color = c.paper)
                Text("Stored locally in %LOCALAPPDATA%\\Moviebox\\data\\moviebox.db", style = MaterialTheme.typography.bodyMedium, color = c.muted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPickLocalVideo,
                    colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Open Video File…", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onPickLocalFolder,
                    colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.paper),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Folder…", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibraryTab.entries.forEach { t ->
                    val selected = t == state.activeTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) c.cyan else c.surfaceHigh)
                            .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { viewModel.onIntent(LibraryIntent.SelectTab(t)) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(t.label, style = MaterialTheme.typography.labelLarge, color = if (selected) c.cyanInk else c.dim)
                    }
                }
            }

            if (state.activeTab == LibraryTab.WATCHLIST && state.watchlist.isNotEmpty()) {
                TextButton(onClick = { viewModel.onIntent(LibraryIntent.ToggleSort) }) {
                    Text(if (state.sortAlphabetical) "Sort: A–Z" else "Sort: Recent", color = c.cyan)
                }
            } else if (state.activeTab == LibraryTab.HISTORY && state.history.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) {
                    Text("Clear History", color = c.danger)
                }
            }
        }

        when (state.activeTab) {
            LibraryTab.WATCHLIST -> {
                val items = if (state.sortAlphabetical) state.watchlist.sortedBy { it.title.lowercase() } else state.watchlist
                if (items.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "Your watchlist is empty",
                            subtitle = "Add movies and TV shows from Home, Discover, or Details."
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        contentPadding = PaddingValues(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items, key = { "${it.type}:${it.id}" }) { item ->
                            Box {
                                DesktopPosterCard(
                                    item = item,
                                    onClick = { viewModel.onIntent(LibraryIntent.OpenMedia(item)) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                IconButton(
                                    onClick = { viewModel.onIntent(LibraryIntent.RemoveFromWatchlist(item)) },
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove", tint = c.paper, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.CONTINUE_WATCHING -> {
                val resumable = state.history.filter { it.hasResumeProgress || it.sourceUri != null }
                if (resumable.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.VideoLibrary,
                            title = "Nothing in Continue Watching",
                            subtitle = "Play a local video file or Public Domain film to track your resume position."
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 260.dp),
                        contentPadding = PaddingValues(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(resumable, key = { it.mediaKey }) { entry ->
                            DesktopLandscapeCard(
                                title = entry.title,
                                subtitle = entry.sourceLabel ?: entry.type.label,
                                imageUrl = TmdbImageUrls.backdrop(entry.backdropPath) ?: TmdbImageUrls.poster(entry.posterPath),
                                progressFraction = if (entry.hasResumeProgress) entry.progressFraction else null,
                                onClick = { viewModel.onIntent(LibraryIntent.ResumeHistory(entry)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (state.history.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.History,
                            title = "No viewing history yet",
                            subtitle = "Titles you inspect or play appear here."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.history, key = { it.mediaKey }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.lineSoft, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.onIntent(LibraryIntent.ResumeHistory(entry)) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleMedium, color = c.paper)
                                    Text(
                                        listOfNotNull(entry.type.label, entry.sourceLabel).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.cyan
                                    )
                                }
                                IconButton(onClick = { viewModel.onIntent(LibraryIntent.RemoveHistory(entry.mediaKey)) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove", tint = c.muted)
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.LOCAL_MEDIA -> {
                if (state.localFiles.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Filled.FolderOpen,
                            title = "No local folder scanned",
                            subtitle = "Choose a folder containing your MP4, MKV, AVI, or MOV files.",
                            actionLabel = "Select Media Folder…",
                            onAction = onPickLocalFolder
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text("Folder: ${state.scannedFolderPath}", style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                        items(state.localFiles, key = { it.sourceId }) { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.lineSoft, RoundedCornerShape(12.dp))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { viewModel.onIntent(LibraryIntent.PlayLocalFile(file)) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = c.cyan)
                                Column(Modifier.weight(1f)) {
                                    Text(file.title, style = MaterialTheme.typography.titleMedium, color = c.paper)
                                    Text("%.1f MB · Local File".format(file.fileSizeBytes / (1024.0 * 1024.0)), style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
