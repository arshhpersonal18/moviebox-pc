package com.moviebox.desktop.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.GlassLevel
import com.moviebox.desktop.core.designsystem.GlassSurface
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.core.playback.PlaybackStatus
import java.util.Locale

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onFullscreenChanged: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val pb = state.playback
    val source = state.source ?: pb.source
    val embedded = source as? PlayableSource.Embedded
    val caps = pb.capabilities
    val c = MovieboxTheme.colors

    var speedMenu by remember { mutableStateOf(false) }
    var audioMenu by remember { mutableStateOf(false) }
    var subMenu by remember { mutableStateOf(false) }
    var prevVolume by remember { mutableStateOf(85) }
    var embedLoading by remember(embedded?.sourceId) { mutableStateOf(embedded != null) }

    LaunchedEffect(embedded?.sourceId) {
        if (embedded != null) embedLoading = true
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is PlayerEffect.FullscreenChanged -> onFullscreenChanged(eff.fullscreen)
                PlayerEffect.NavigateBack -> onBack()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { ev ->
                if (embedded != null) {
                    when (ev.key) {
                        Key.F -> {
                            viewModel.onIntent(PlayerIntent.ToggleFullscreen)
                            true
                        }
                        Key.Escape -> {
                            if (state.isFullscreen) viewModel.onIntent(PlayerIntent.ToggleFullscreen)
                            else viewModel.onIntent(PlayerIntent.Close)
                            true
                        }
                        else -> false
                    }
                } else {
                    when (ev.key) {
                        Key.Spacebar -> {
                            viewModel.onIntent(PlayerIntent.TogglePlayPause)
                            true
                        }
                        Key.DirectionLeft -> {
                            viewModel.onIntent(PlayerIntent.SeekBy(-10_000L))
                            true
                        }
                        Key.DirectionRight -> {
                            viewModel.onIntent(PlayerIntent.SeekBy(10_000L))
                            true
                        }
                        Key.DirectionUp -> {
                            viewModel.onIntent(PlayerIntent.SetVolume(pb.volume + 10))
                            true
                        }
                        Key.DirectionDown -> {
                            viewModel.onIntent(PlayerIntent.SetVolume(pb.volume - 10))
                            true
                        }
                        Key.F -> {
                            viewModel.onIntent(PlayerIntent.ToggleFullscreen)
                            true
                        }
                        Key.Escape -> {
                            if (state.isFullscreen) viewModel.onIntent(PlayerIntent.ToggleFullscreen)
                            else viewModel.onIntent(PlayerIntent.Close)
                            true
                        }
                        else -> false
                    }
                }
            }
    ) {
        // Top Cinema Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.inkDeep)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassSurface(level = GlassLevel.SUBTLE, shape = CircleShape) {
                IconButton(onClick = { viewModel.onIntent(PlayerIntent.Close) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = c.paper)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = source?.title ?: "Player",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (embedded != null) {
                    val meta = listOfNotNull(
                        embedded.providerName,
                        embedded.providerBadge,
                        embedded.episodeLabel,
                        embedded.episodeTitle
                    ).joinToString("  ·  ")
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = c.cyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    source?.let { src ->
                        val licenseLine = listOfNotNull(src.licenseLabel, src.attribution).joinToString(" · ")
                        Text(licenseLine, style = MaterialTheme.typography.labelSmall, color = c.cyan, maxLines = 1)
                    }
                }
            }
            if (embedded != null) {
                if (embedLoading) {
                    CircularProgressIndicator(
                        color = c.cyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Connecting…", style = MaterialTheme.typography.labelSmall, color = c.dim)
                }
                TextButton(onClick = { openExternalUrl(embedded.uri) }) {
                    Text("Open in Browser", color = c.cyan, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (embedded != null && embedLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = c.cyan,
                trackColor = c.lineSoft
            )
        }

        // Video Surface
        Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
            if (embedded != null) {
                EmbeddedWebPlayer(
                    url = embedded.uri,
                    onLoadingChanged = { embedLoading = it },
                    modifier = Modifier.fillMaxSize()
                )

                if (embedLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = c.cyan)
                            Text(
                                "Loading ${embedded.providerName}…",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "Starting secure embedded Chromium view",
                                color = c.muted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            } else {
                val surface = viewModel.engine.videoSurface()
                if (surface != null && caps.isEngineAvailable) {
                    SwingPanel(
                        background = Color.Black,
                        factory = { surface },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (pb.status == PlaybackStatus.LOADING || pb.status == PlaybackStatus.BUFFERING) {
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = c.cyan)
                        Text(
                            if (pb.status == PlaybackStatus.BUFFERING) "Buffering ${pb.bufferingPercent.toInt()}%…" else "Loading media…",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                val pbError = pb.error
                if (pbError != null) {
                    GlassSurface(
                        level = GlassLevel.PROMINENT,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.align(Alignment.Center).padding(32.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Playback Unavailable", style = MaterialTheme.typography.titleLarge, color = c.paper)
                            Text(pbError.message, style = MaterialTheme.typography.bodyMedium, color = c.dim)
                            Button(
                                onClick = { viewModel.onIntent(PlayerIntent.Retry) },
                                colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }

        if (embedded != null) {
            // Embedded Web Player Controls: streaming source bar + episode navigation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.inkDeep)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StreamingServers.ALL.forEach { server ->
                        val selected = server.id == embedded.providerId
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) c.cyan else c.surfaceHigh)
                                .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(10.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { viewModel.onIntent(PlayerIntent.SwitchServer(server.id)) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                server.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) c.cyanInk else c.paper
                            )
                            Text(
                                server.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) c.cyanInk.copy(alpha = 0.75f) else c.muted
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (embedded.mediaType == MediaType.TV) {
                            OutlinedButtonCompact(
                                label = "Previous",
                                enabled = embedded.episode > 1,
                                onClick = { viewModel.onIntent(PlayerIntent.SkipEpisode(-1)) }
                            )
                            OutlinedButtonCompact(
                                label = "Next Episode",
                                enabled = true,
                                onClick = { viewModel.onIntent(PlayerIntent.SkipEpisode(1)) }
                            )
                            Text(
                                text = buildString {
                                    append("S${embedded.season} · E${embedded.episode}")
                                    embedded.episodeTitle?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = c.dim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        } else {
                            Text(
                                "Embedded web stream · switch source if playback stalls",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            embedded.providerName,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.cyan
                        )
                        IconButton(onClick = { viewModel.onIntent(PlayerIntent.ToggleFullscreen) }) {
                            Icon(
                                imageVector = if (state.isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "Fullscreen (F)",
                                tint = c.paper
                            )
                        }
                    }
                }
            }
        } else {
            // Bottom Controls Bar for native LibVLC playback
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.inkDeep)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                if (caps.canSeek && pb.durationMs > 0L) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(formatMs(pb.positionMs), style = MaterialTheme.typography.labelSmall, color = c.dim)
                        Slider(
                            value = pb.progressFraction,
                            onValueChange = { frac ->
                                viewModel.onIntent(PlayerIntent.SeekTo((frac * pb.durationMs).toLong()))
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = c.cyan,
                                activeTrackColor = c.cyan,
                                inactiveTrackColor = c.line
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(formatMs(pb.durationMs), style = MaterialTheme.typography.labelSmall, color = c.dim)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = { viewModel.onIntent(PlayerIntent.TogglePlayPause) },
                            enabled = caps.isEngineAvailable
                        ) {
                            Icon(
                                imageVector = if (pb.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play/Pause (Space)",
                                tint = c.cyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        if (caps.canSeek) {
                            IconButton(onClick = { viewModel.onIntent(PlayerIntent.SeekBy(-10_000L)) }) {
                                Icon(Icons.Filled.Replay10, contentDescription = "-10s", tint = c.paper)
                            }
                            IconButton(onClick = { viewModel.onIntent(PlayerIntent.SeekBy(10_000L)) }) {
                                Icon(Icons.Filled.Forward10, contentDescription = "+10s", tint = c.paper)
                            }
                        }
                        if (caps.canControlVolume) {
                            IconButton(onClick = {
                                if (pb.volume > 0) {
                                    prevVolume = pb.volume
                                    viewModel.onIntent(PlayerIntent.SetVolume(0))
                                } else {
                                    viewModel.onIntent(PlayerIntent.SetVolume(prevVolume.coerceAtLeast(20)))
                                }
                            }) {
                                Icon(
                                    imageVector = if (pb.volume == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = c.paper
                                )
                            }
                            Slider(
                                value = pb.volume / 100f,
                                onValueChange = { viewModel.onIntent(PlayerIntent.SetVolume((it * 100).toInt())) },
                                colors = SliderDefaults.colors(thumbColor = c.cyan, activeTrackColor = c.cyan),
                                modifier = Modifier.width(110.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (caps.canChangeSpeed) {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(c.surfaceHigh)
                                        .clickable { speedMenu = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Speed, contentDescription = null, tint = c.cyan, modifier = Modifier.size(16.dp))
                                    Text("${pb.playbackSpeed}x", style = MaterialTheme.typography.labelLarge, color = c.paper)
                                }
                                DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }, containerColor = c.surfaceHigh) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x", color = if (spd == pb.playbackSpeed) c.cyan else c.paper) },
                                            onClick = {
                                                viewModel.onIntent(PlayerIntent.SetSpeed(spd))
                                                speedMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (caps.canSelectAudioTrack && pb.audioTracks.isNotEmpty()) {
                            Box {
                                IconButton(onClick = { audioMenu = true }) {
                                    Icon(Icons.Filled.Audiotrack, contentDescription = "Audio track", tint = c.paper)
                                }
                                DropdownMenu(expanded = audioMenu, onDismissRequest = { audioMenu = false }, containerColor = c.surfaceHigh) {
                                    pb.audioTracks.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t.name, color = if (t.id == pb.selectedAudioTrackId) c.cyan else c.paper) },
                                            onClick = {
                                                viewModel.onIntent(PlayerIntent.SelectAudioTrack(t.id))
                                                audioMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (caps.canSelectSubtitleTrack && pb.subtitleTracks.isNotEmpty()) {
                            Box {
                                IconButton(onClick = { subMenu = true }) {
                                    Icon(Icons.Filled.ClosedCaption, contentDescription = "Subtitles", tint = c.paper)
                                }
                                DropdownMenu(expanded = subMenu, onDismissRequest = { subMenu = false }, containerColor = c.surfaceHigh) {
                                    pb.subtitleTracks.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t.name, color = if (t.id == pb.selectedSubtitleTrackId) c.cyan else c.paper) },
                                            onClick = {
                                                viewModel.onIntent(PlayerIntent.SelectSubtitleTrack(t.id))
                                                subMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(onClick = { viewModel.onIntent(PlayerIntent.ToggleFullscreen) }) {
                            Icon(
                                imageVector = if (state.isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "Fullscreen (F)",
                                tint = c.paper
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlinedButtonCompact(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val c = MovieboxTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.surfaceHigh)
            .border(1.dp, c.lineSoft, RoundedCornerShape(8.dp))
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand).clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) c.paper else c.muted
        )
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
