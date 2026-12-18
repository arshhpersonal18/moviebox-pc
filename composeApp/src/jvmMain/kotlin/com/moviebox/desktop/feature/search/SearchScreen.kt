package com.moviebox.desktop.feature.search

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.DesktopPosterCard
import com.moviebox.desktop.core.designsystem.EmptyStatePanel
import com.moviebox.desktop.core.designsystem.ErrorStatePanel
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.designsystem.SectionHeader
import com.moviebox.desktop.core.designsystem.SkeletonRow
import com.moviebox.desktop.core.model.MediaItem

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenDetails: (MediaItem) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val c = MovieboxTheme.colors

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is SearchEffect.NavigateToDetails -> onOpenDetails(eff.item)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 20.dp)) {
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Search", style = MaterialTheme.typography.displayLarge, color = c.paper)
            OutlinedTextField(
                value = state.query,
                onValueChange = { viewModel.onIntent(SearchIntent.QueryChanged(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { ev ->
                        if (ev.key == Key.Enter) {
                            viewModel.onIntent(SearchIntent.SubmitSearch)
                            true
                        } else false
                    },
                placeholder = { Text("Search movies and TV shows… (Press Enter to open top match)", color = c.muted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = c.cyan) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onIntent(SearchIntent.ClearQuery) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = c.muted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.onIntent(SearchIntent.SubmitSearch) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.cyan,
                    unfocusedBorderColor = c.line,
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surface,
                    cursorColor = c.cyan,
                    focusedTextColor = c.paper,
                    unfocusedTextColor = c.paper
                ),
                shape = RoundedCornerShape(14.dp)
            )

            if (state.query.trim().length >= 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchFilter.entries.forEach { f ->
                        val selected = f == state.filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) c.cyan else c.surfaceHigh)
                                .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { viewModel.onIntent(SearchIntent.SelectFilter(f)) }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(f.label, style = MaterialTheme.typography.labelLarge, color = if (selected) c.cyanInk else c.dim)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            state.query.trim().length < 2 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.recentSearches.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                SectionHeader(
                                    title = "Recent Searches",
                                    actionLabel = "Clear History",
                                    onAction = { viewModel.onIntent(SearchIntent.ClearHistory) }
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(state.recentSearches) { q ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(c.surfaceHigh)
                                                .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .clickable { viewModel.onIntent(SearchIntent.QueryChanged(q)) }
                                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Text(q, style = MaterialTheme.typography.bodyMedium, color = c.paper)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (state.trending.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text("Popular Today", style = MaterialTheme.typography.titleLarge, color = c.paper)
                        }
                        items(state.trending, key = { "tr_${it.type}_${it.id}" }) { item ->
                            DesktopPosterCard(
                                item = item,
                                onClick = { viewModel.onIntent(SearchIntent.OpenMedia(item)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            state.error != null && state.results.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    ErrorStatePanel(
                        message = state.error ?: "Search failed.",
                        onRetry = { viewModel.onIntent(SearchIntent.SubmitSearch) }
                    )
                }
            }

            state.isSearching && state.results.isEmpty() -> {
                Column(Modifier.fillMaxSize()) {
                    SkeletonRow(120.dp)
                    SkeletonRow(150.dp)
                }
            }

            state.results.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.SearchOff,
                        title = "No results found",
                        subtitle = "No movies or TV shows matched “${state.query.trim()}”."
                    )
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.results, key = { "${it.type}:${it.id}" }) { item ->
                        DesktopPosterCard(
                            item = item,
                            onClick = { viewModel.onIntent(SearchIntent.OpenMedia(item)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Button(
                                    onClick = { viewModel.onIntent(SearchIntent.LoadNextPage) },
                                    enabled = !state.isSearching,
                                    colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.cyan),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (state.isSearching) "Loading…" else "Load more results")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
