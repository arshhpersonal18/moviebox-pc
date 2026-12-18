package com.moviebox.desktop.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.moviebox.desktop.core.designsystem.ContinueWatchingRow
import com.moviebox.desktop.core.designsystem.EaseOutExpo
import com.moviebox.desktop.core.designsystem.ErrorStatePanel
import com.moviebox.desktop.core.designsystem.MediaRow
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.designsystem.PublicDomainRow
import com.moviebox.desktop.core.designsystem.SkeletonBox
import com.moviebox.desktop.core.designsystem.SkeletonRow
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.network.api.TmdbImageUrls
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenDetails: (MediaItem) -> Unit,
    onPlaySource: (PlayableSource, Long) -> Unit,
    onPickLocalVideo: () -> Unit,
    onToast: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val c = MovieboxTheme.colors

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.NavigateToDetails -> onOpenDetails(effect.item)
                is HomeEffect.NavigateToPlayer -> onPlaySource(effect.source, effect.resumeMs)
                is HomeEffect.ShowMessage -> onToast(effect.message)
            }
        }
    }

    LaunchedEffect(state.featured.size) {
        if (state.featured.size <= 1) return@LaunchedEffect
        while (true) {
            delay(7500)
            val next = (state.heroIndex + 1) % state.featured.size
            viewModel.onIntent(HomeIntent.SelectHero(next))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Banner
        item(key = "hero") {
            if (state.isLoading && state.featured.isEmpty()) {
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth().height(420.dp),
                    shape = RoundedCornerShape(0.dp)
                )
            } else if (state.featured.isNotEmpty()) {
                val idx = state.heroIndex.coerceIn(0, state.featured.lastIndex)
                val hero = state.featured[idx]
                val saved = state.watchlistKeys.contains("${hero.type.apiValue}:${hero.id}")

                Box(modifier = Modifier.fillMaxWidth().height(430.dp)) {
                    AnimatedContent(
                        targetState = hero,
                        transitionSpec = {
                            fadeIn(tween(420, easing = EaseOutExpo)) togetherWith fadeOut(tween(260))
                        },
                        label = "desktop_hero"
                    ) { target ->
                        AsyncImage(
                            model = TmdbImageUrls.backdropOriginal(target.backdropPath)
                                ?: TmdbImageUrls.poster(target.posterPath),
                            contentDescription = target.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to c.ink.copy(alpha = 0.92f),
                                    0.55f to c.ink.copy(alpha = 0.48f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.65f to c.ink.copy(alpha = 0.35f),
                                    1.0f to c.ink
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(0.62f)
                            .padding(horizontal = 32.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val meta = buildList {
                            add(hero.type.label)
                            hero.year?.let { add(it) }
                            if (hero.voteAverage > 0) add("★ %.1f".format(hero.voteAverage))
                        }.joinToString("  ·  ")
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = c.cyan)
                        Text(
                            text = hero.title,
                            style = MaterialTheme.typography.displayLarge,
                            color = c.paper,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (hero.overview.isNotBlank()) {
                            Text(
                                text = hero.overview,
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.dim,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { viewModel.onIntent(HomeIntent.OpenMedia(hero)) },
                                colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("View Details", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { viewModel.onIntent(HomeIntent.ToggleWatchlist(hero)) },
                                border = BorderStroke(1.dp, if (saved) c.cyan else c.line),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(
                                    imageVector = if (saved) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = if (saved) c.cyan else c.paper,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (saved) "In My List" else "Add to My List",
                                    color = if (saved) c.cyan else c.paper,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(
                                onClick = onPickLocalVideo,
                                border = BorderStroke(1.dp, c.line),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = c.paper, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Local Video", color = c.paper, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(28.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(state.featured.size) { dotIdx ->
                            val active = dotIdx == idx
                            Box(
                                modifier = Modifier
                                    .height(4.dp)
                                    .width(if (active) 24.dp else 8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) c.cyan else c.line)
                                    .clickable { viewModel.onIntent(HomeIntent.SelectHero(dotIdx)) }
                            )
                        }
                    }
                }
            }
        }

        if (state.error != null) {
            item(key = "error") {
                ErrorStatePanel(
                    message = state.error ?: "Unable to reach catalog.",
                    onRetry = { viewModel.onIntent(HomeIntent.Refresh) },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }

        if (state.isLoading && state.trending.isEmpty() && state.publicDomain.isEmpty()) {
            item(key = "skel1") { SkeletonRow(180.dp) }
            item(key = "skel2") { SkeletonRow(150.dp) }
        } else {
            item(key = "continue") {
                ContinueWatchingRow(
                    entries = state.continueWatching,
                    onClick = { viewModel.onIntent(HomeIntent.ResumeHistory(it)) }
                )
            }
            item(key = "public_domain") {
                PublicDomainRow(
                    title = "Public Domain Cinema (Playable Now)",
                    items = state.publicDomain,
                    onClick = { viewModel.onIntent(HomeIntent.PlayPublicDomain(it)) }
                )
            }
            item(key = "trending") {
                MediaRow("Trending Now", state.trending, onClick = { viewModel.onIntent(HomeIntent.OpenMedia(it)) })
            }
            item(key = "pop_movies") {
                MediaRow("Popular Movies", state.popularMovies, onClick = { viewModel.onIntent(HomeIntent.OpenMedia(it)) })
            }
            item(key = "pop_tv") {
                MediaRow("Popular TV Shows", state.popularTv, onClick = { viewModel.onIntent(HomeIntent.OpenMedia(it)) })
            }
            item(key = "top_rated") {
                MediaRow("Top Rated", state.topRated, onClick = { viewModel.onIntent(HomeIntent.OpenMedia(it)) })
            }
            item(key = "upcoming") {
                MediaRow("Upcoming Releases", state.upcoming, onClick = { viewModel.onIntent(HomeIntent.OpenMedia(it)) })
            }
            item(key = "anime") {
                MediaRow("Anime", state.anime, onClick = { viewModel.onIntent(HomeIntent.OpenMedia(it)) })
            }
        }
    }
}
