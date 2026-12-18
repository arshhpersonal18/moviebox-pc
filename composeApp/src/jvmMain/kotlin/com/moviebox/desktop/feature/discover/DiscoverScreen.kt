package com.moviebox.desktop.feature.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.DesktopLandscapeCard
import com.moviebox.desktop.core.designsystem.DesktopPosterCard
import com.moviebox.desktop.core.designsystem.EmptyStatePanel
import com.moviebox.desktop.core.designsystem.ErrorStatePanel
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.designsystem.SkeletonRow
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onOpenDetails: (MediaItem) -> Unit,
    onPlaySource: (PlayableSource) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val c = MovieboxTheme.colors

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is DiscoverEffect.NavigateToDetails -> onOpenDetails(eff.item)
                is DiscoverEffect.NavigateToPlayer -> onPlaySource(eff.source)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 20.dp)) {
        Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Discover", style = MaterialTheme.typography.displayLarge, color = c.paper)
            Text(
                "Browse TMDB catalog with real genre, year, rating and language filters, plus playable Public Domain cinema.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        }

        // Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DiscoverCategory.entries) { cat ->
                FilterPill(
                    label = cat.label,
                    selected = cat == state.category,
                    onClick = { viewModel.onIntent(DiscoverIntent.SelectCategory(cat)) }
                )
            }
        }

        // Working Filters Bar
        if (state.category != DiscoverCategory.PUBLIC_DOMAIN) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DiscoverSort.entries) { sort ->
                    FilterPill(
                        label = sort.label,
                        selected = sort == state.sort,
                        onClick = { viewModel.onIntent(DiscoverIntent.SelectSort(sort)) }
                    )
                }
                item {
                    val years = listOf(null to "Any Year", 2026 to "2026", 2025 to "2025", 2024 to "2024", 2020 to "2020")
                    val idx = years.indexOfFirst { it.first == state.selectedYear }.coerceAtLeast(0)
                    val next = years[(idx + 1) % years.size]
                    FilterPill(
                        label = years[idx].second,
                        selected = state.selectedYear != null,
                        onClick = { viewModel.onIntent(DiscoverIntent.SelectYear(next.first)) }
                    )
                }
                item {
                    val ratings = listOf(null to "Any Rating", 7.0 to "7.0+ ★", 8.0 to "8.0+ ★")
                    val idx = ratings.indexOfFirst { it.first == state.minRating }.coerceAtLeast(0)
                    val next = ratings[(idx + 1) % ratings.size]
                    FilterPill(
                        label = ratings[idx].second,
                        selected = state.minRating != null,
                        onClick = { viewModel.onIntent(DiscoverIntent.SelectMinRating(next.first)) }
                    )
                }
                if (state.category == DiscoverCategory.MOVIES || state.category == DiscoverCategory.TV) {
                    item {
                        val langs = listOf(null to "All Languages", "en" to "English", "ja" to "Japanese", "ko" to "Korean", "fr" to "French")
                        val idx = langs.indexOfFirst { it.first == state.selectedLanguage }.coerceAtLeast(0)
                        val next = langs[(idx + 1) % langs.size]
                        FilterPill(
                            label = langs[idx].second,
                            selected = state.selectedLanguage != null,
                            onClick = { viewModel.onIntent(DiscoverIntent.SelectLanguage(next.first)) }
                        )
                    }
                }
            }
        }

        if (state.genres.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterPill(
                        label = "All Genres",
                        selected = state.selectedGenreId == null,
                        onClick = { viewModel.onIntent(DiscoverIntent.SelectGenre(null)) }
                    )
                }
                items(state.genres, key = { it.first }) { (id, name) ->
                    FilterPill(
                        label = name,
                        selected = state.selectedGenreId == id,
                        onClick = { viewModel.onIntent(DiscoverIntent.SelectGenre(if (state.selectedGenreId == id) null else id)) }
                    )
                }
            }
        }

        when {
            state.error != null && state.items.isEmpty() && state.publicDomainItems.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    ErrorStatePanel(
                        message = state.error ?: "Failed to load catalog.",
                        onRetry = { viewModel.onIntent(DiscoverIntent.Retry) }
                    )
                }
            }

            state.isLoading && state.items.isEmpty() && state.publicDomainItems.isEmpty() -> {
                Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                    SkeletonRow(140.dp)
                    SkeletonRow(140.dp)
                }
            }

            state.category == DiscoverCategory.PUBLIC_DOMAIN -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 260.dp),
                    contentPadding = PaddingValues(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.publicDomainItems, key = { it.identifier }) { pd ->
                        DesktopLandscapeCard(
                            title = pd.title,
                            subtitle = listOfNotNull(pd.year, pd.licenseLabel).joinToString(" · "),
                            imageUrl = pd.thumbnailUrl,
                            onClick = { viewModel.onIntent(DiscoverIntent.PlayPublicDomain(pd)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            state.items.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Explore,
                        title = "No titles match these filters",
                        subtitle = "Try clearing the year, rating, or genre filter."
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
                    items(state.items, key = { "${it.type}:${it.id}" }) { item ->
                        DesktopPosterCard(
                            item = item,
                            onClick = { viewModel.onIntent(DiscoverIntent.OpenMedia(item)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.hasMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Button(
                                    onClick = { viewModel.onIntent(DiscoverIntent.LoadNextPage) },
                                    enabled = !state.isLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.cyan),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (state.isLoading) "Loading…" else "Load more titles")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) c.cyan else c.surfaceHigh)
            .border(1.dp, if (selected) c.cyan else c.lineSoft, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) c.cyanInk else c.dim
        )
    }
}
