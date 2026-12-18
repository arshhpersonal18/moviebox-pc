package com.moviebox.desktop.feature.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.moviebox.desktop.core.designsystem.ErrorStatePanel
import com.moviebox.desktop.core.designsystem.GlassLevel
import com.moviebox.desktop.core.designsystem.GlassSurface
import com.moviebox.desktop.core.designsystem.MediaRow
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.designsystem.SectionHeader
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.core.network.api.TmdbImageUrls

@Composable
fun DetailsScreen(
    viewModel: DetailsViewModel,
    type: MediaType,
    id: Int,
    onBack: () -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onPickLocalForItem: (MediaItem) -> Unit,
    onPlaySource: (PlayableSource, MediaItem?) -> Unit,
    onToast: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val c = MovieboxTheme.colors

    LaunchedEffect(type, id) {
        viewModel.onIntent(DetailsIntent.Load(type, id))
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is DetailsEffect.NavigateToDetails -> onOpenDetails(eff.item)
                is DetailsEffect.NavigateToPlayer -> onPlaySource(eff.source, eff.linkedItem)
                is DetailsEffect.ShowMessage -> onToast(eff.message)
            }
        }
    }

    val d = state.details
    if (d == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassSurface(
                level = GlassLevel.SUBTLE,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopStart).padding(24.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = c.paper)
                }
            }
            if (state.error != null) {
                ErrorStatePanel(
                    message = state.error ?: "Unable to load title details.",
                    onRetry = { viewModel.onIntent(DetailsIntent.Load(type, id)) },
                    modifier = Modifier.padding(48.dp)
                )
            } else {
                CircularProgressIndicator(color = c.cyan)
            }
        }
        return
    }

    val item = d.item
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Backdrop + Floating Poster & Metadata
        item(key = "hero") {
            Box(modifier = Modifier.fillMaxWidth().height(420.dp)) {
                AsyncImage(
                    model = TmdbImageUrls.backdropOriginal(item.backdropPath) ?: TmdbImageUrls.poster(item.posterPath),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(0.0f to c.ink.copy(alpha = 0.45f), 0.55f to c.ink.copy(alpha = 0.65f), 1.0f to c.ink)
                    )
                )

                GlassSurface(
                    level = GlassLevel.PROMINENT,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopStart).padding(20.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = c.paper)
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(160.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surfaceHigh)
                            .border(1.dp, c.line, RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = TmdbImageUrls.poster(item.posterPath),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val meta = buildList {
                            add(item.type.label)
                            item.releaseDate?.let { add(it) }
                            d.runtimeMinutes?.let { add("$it min") }
                            if (item.voteAverage > 0) add("★ %.1f TMDB".format(item.voteAverage))
                        }.joinToString("  ·  ")
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = c.cyan)
                        Text(item.title, style = MaterialTheme.typography.displayLarge, color = c.paper)
                        d.tagline?.let {
                            Text("“$it”", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, color = c.dim)
                        }
                        if (d.genres.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                d.genres.forEach { g ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(c.glassProminent)
                                            .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(g, style = MaterialTheme.typography.labelSmall, color = c.dim)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.onIntent(DetailsIntent.PlayEmbedded(null)) },
                                colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (item.type == MediaType.TV) {
                                        val ep = state.episodes.firstOrNull { it.number == 1 } ?: state.episodes.firstOrNull()
                                        "Watch S${state.selectedSeason} · E${ep?.number ?: 1}"
                                    } else "Watch Now",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(
                                onClick = { onPickLocalForItem(item) },
                                border = BorderStroke(1.dp, c.line),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = c.paper, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Play Local File…", style = MaterialTheme.typography.labelLarge, color = c.paper)
                            }
                            OutlinedButton(
                                onClick = { viewModel.onIntent(DetailsIntent.ToggleWatchlist) },
                                border = BorderStroke(1.dp, if (state.isInWatchlist) c.cyan else c.line),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(42.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isInWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (state.isInWatchlist) c.cyan else c.paper,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.isInWatchlist) "Saved in My List" else "Add to My List",
                                    color = if (state.isInWatchlist) c.cyan else c.paper,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Licensing & Synopsis
        item(key = "overview") {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (item.overview.isNotBlank()) {
                    Text(item.overview, style = MaterialTheme.typography.bodyLarge, color = c.dim)
                }
                GlassSurface(level = GlassLevel.SUBTLE, shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = c.cyan, modifier = Modifier.size(18.dp))
                        Text(
                            "Watch Now opens the selected source in the in-app web player. Streams are supplied by third-party providers — if a source is slow or unavailable, pick a different server below or save the title to My List while trying another.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.muted
                        )
                    }
                }
            }
        }

        // Streaming server picker
        item(key = "sources") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Streaming Sources")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StreamingServers.ALL, key = { it.id }) { server ->
                        val selected = state.selectedServerId == server.id
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) c.cyan else c.surfaceHigh)
                                .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(12.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { viewModel.onIntent(DetailsIntent.SelectServer(server.id)) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = server.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) c.cyanInk else c.paper
                            )
                            Text(
                                text = if (selected) "Selected · ${server.badge}" else server.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) c.cyanInk.copy(alpha = 0.75f) else c.muted
                            )
                        }
                    }
                }
            }
        }

        // Seasons & Episodes (TV)
        if (type == MediaType.TV && d.seasons.isNotEmpty()) {
            item(key = "seasons") {
                Column {
                    SectionHeader("Seasons & Episodes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(d.seasons, key = { it.number }) { s ->
                            val selected = s.number == state.selectedSeason
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) c.cyan else c.surfaceHigh)
                                    .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { viewModel.onIntent(DetailsIntent.SelectSeason(s.number)) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(s.name, style = MaterialTheme.typography.labelLarge, color = if (selected) c.cyanInk else c.dim)
                            }
                        }
                    }
                }
            }

            if (state.episodesLoading) {
                item { Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = c.cyan) } }
            } else {
                items(state.episodes, key = { "ep_${state.selectedSeason}_${it.number}" }) { ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface)
                            .border(1.dp, c.lineSoft, RoundedCornerShape(12.dp))
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { viewModel.onIntent(DetailsIntent.PlayEmbedded(ep)) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.surfaceHigh)
                        ) {
                            AsyncImage(
                                model = TmdbImageUrls.backdrop(ep.stillPath),
                                contentDescription = ep.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${ep.number}. ${ep.name}", style = MaterialTheme.typography.titleMedium, color = c.paper)
                            ep.airDate?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = c.cyan) }
                            if (ep.overview.isNotBlank()) {
                                Text(ep.overview, style = MaterialTheme.typography.bodyMedium, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(
                            onClick = { viewModel.onIntent(DetailsIntent.PlayEmbedded(ep)) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.cyan.copy(alpha = 0.14f))
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play episode ${ep.number}", tint = c.cyan)
                        }
                    }
                }
            }
        }

        // Cast
        if (d.cast.isNotEmpty()) {
            item(key = "cast") {
                Column {
                    SectionHeader("Cast")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(d.cast, key = { "${it.name}_${it.character}" }) { member ->
                            Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceHigh)
                                        .border(1.dp, c.lineSoft, CircleShape)
                                ) {
                                    AsyncImage(
                                        model = TmdbImageUrls.profile(member.profilePath),
                                        contentDescription = member.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(member.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = c.paper, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (member.character.isNotBlank()) {
                                    Text(member.character, style = MaterialTheme.typography.labelSmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (d.recommendations.isNotEmpty()) {
            item(key = "recs") {
                MediaRow("Recommended", d.recommendations, onClick = { viewModel.onIntent(DetailsIntent.OpenSimilar(it)) })
            }
        }
        if (d.similar.isNotEmpty()) {
            item(key = "similar") {
                MediaRow("Similar Titles", d.similar, onClick = { viewModel.onIntent(DetailsIntent.OpenSimilar(it)) })
            }
        }
    }
}
