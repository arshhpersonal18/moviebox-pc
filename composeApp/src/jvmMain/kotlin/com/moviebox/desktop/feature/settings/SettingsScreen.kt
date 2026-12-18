package com.moviebox.desktop.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.GlassLevel
import com.moviebox.desktop.core.designsystem.GlassSurface
import com.moviebox.desktop.core.designsystem.MovieboxLogo
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.designsystem.SectionHeader
import com.moviebox.desktop.core.model.AppPaths
import com.moviebox.desktop.core.model.AppVersion
import com.moviebox.desktop.core.model.StreamingServers
import com.moviebox.desktop.core.model.ThemeMode
import java.awt.Desktop
import java.net.URI

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onToast: (String) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val s = state.settings
    val c = MovieboxTheme.colors

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { eff ->
            when (eff) {
                is SettingsEffect.ShowMessage -> onToast(eff.message)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column {
                Text("Settings", style = MaterialTheme.typography.displayLarge, color = c.paper)
                Text("Configure appearance, playback, storage, and application updates.", style = MaterialTheme.typography.bodyMedium, color = c.muted)
            }
        }

        // Appearance
        item(key = "appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Appearance", modifier = Modifier.padding(0.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == s.themeMode
                        val previewBg = when (mode) {
                            ThemeMode.DARK -> Color(0xFF07080A)
                            ThemeMode.LIGHT -> Color(0xFFF6F3EC)
                            ThemeMode.SYSTEM -> Color(0xFF171A21)
                        }
                        val previewAccent = if (mode == ThemeMode.LIGHT) Color(0xFF0084AA) else Color(0xFF00D2FF)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) c.cyan.copy(alpha = 0.12f) else c.surface)
                                .border(if (selected) 1.5.dp else 1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(14.dp))
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { viewModel.onIntent(SettingsIntent.SetTheme(mode)) }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(previewBg)
                                    .border(1.dp, c.lineSoft, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .width(42.dp)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(previewAccent)
                                )
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = previewAccent, modifier = Modifier.align(Alignment.TopEnd).size(16.dp))
                                }
                            }
                            Text(mode.label, style = MaterialTheme.typography.titleMedium, color = if (selected) c.cyan else c.paper)
                            Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                    }
                }
            }
        }

        // Playback Preferences
        item(key = "playback") {
            GlassSurface(level = GlassLevel.SUBTLE, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Playback", style = MaterialTheme.typography.titleLarge, color = c.paper)

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Default volume: ${s.defaultVolume}%", style = MaterialTheme.typography.bodyLarge, color = c.dim)
                        Slider(
                            value = s.defaultVolume / 100f,
                            onValueChange = { viewModel.onIntent(SettingsIntent.SetDefaultVolume((it * 100).toInt())) },
                            colors = SliderDefaults.colors(thumbColor = c.cyan, activeTrackColor = c.cyan),
                            modifier = Modifier.width(220.dp)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Default playback speed: ${s.defaultPlaybackSpeed}x", style = MaterialTheme.typography.bodyLarge, color = c.dim)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1.0f, 1.25f, 1.5f).forEach { spd ->
                                val active = s.defaultPlaybackSpeed == spd
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) c.cyan else c.surfaceHigh)
                                        .clickable { viewModel.onIntent(SettingsIntent.SetDefaultSpeed(spd)) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("${spd}x", style = MaterialTheme.typography.labelLarge, color = if (active) c.cyanInk else c.dim)
                                }
                            }
                        }
                    }

                    ToggleRow(
                        title = "Start fullscreen when opening video",
                        checked = s.startFullscreenOnPlay,
                        onCheckedChange = { viewModel.onIntent(SettingsIntent.SetStartFullscreen(it)) }
                    )

                    Text(
                        "Playback: Space (Play/Pause) · ←/→ (±10s) · ↑/↓ (Volume) · F (Theater Fullscreen) · Esc (Exit) · Ctrl+1–5 (Navigate). Web streams use the in-app source bar and episode controls instead of transport keys.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.muted
                    )
                }
            }
        }

        // Streaming Sources & Storage
        item(key = "storage") {
            GlassSurface(level = GlassLevel.SUBTLE, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Streaming Sources & Storage", style = MaterialTheme.typography.titleLarge, color = c.paper)
                    Text(
                        "Choose the default web player used by Watch Now. Streams are supplied by third-party embeds — if one refuses to load, switch to another source from the player bar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StreamingServers.ALL.forEach { server ->
                            val selected = server.id == s.defaultStreamingServerId
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) c.cyan else c.surfaceHigh)
                                    .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(10.dp))
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { viewModel.onIntent(SettingsIntent.SetDefaultStreamingServer(server.id)) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = server.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) c.cyanInk else c.paper
                                )
                                Text(
                                    text = if (selected) "Default" else server.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) c.cyanInk.copy(alpha = 0.75f) else c.muted
                                )
                            }
                        }
                    }
                    Text("Database: ${AppPaths.databaseFile.absolutePath}", style = MaterialTheme.typography.labelSmall, color = c.muted)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Image Cache: %.2f MB".format(state.cacheSizeMb), style = MaterialTheme.typography.bodyLarge, color = c.dim)
                        Button(
                            onClick = { viewModel.onIntent(SettingsIntent.ClearCache) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.paper),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Clear Cache")
                        }
                    }
                }
            }
        }

        // Application & Updates
        item(key = "about") {
            GlassSurface(level = GlassLevel.PROMINENT, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MovieboxLogo(size = 38)
                        Column(Modifier.weight(1f)) {
                            Text("${AppVersion.PRODUCT_NAME} v${AppVersion.NAME}", style = MaterialTheme.typography.titleLarge, color = c.paper)
                            Text("Kotlin · Compose Multiplatform Desktop · LibVLC + Embedded Chromium", style = MaterialTheme.typography.bodyMedium, color = c.cyan)
                        }
                        Button(
                            onClick = { viewModel.onIntent(SettingsIntent.CheckForUpdates) },
                            enabled = !state.checkingUpdate,
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.cyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (state.checkingUpdate) "Checking…" else "Check for Updates")
                        }
                    }

                    state.latestRelease?.let { rel ->
                        val isNewer = rel.versionName != AppVersion.NAME
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isNewer) "Update available: ${rel.tagName}" else "Up to date (${rel.tagName})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isNewer) c.cyan else c.success
                            )
                            Button(
                                onClick = { openUrl(rel.installerUrl ?: rel.htmlUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (isNewer) "Download Update" else "View Release")
                            }
                        }
                    }

                    state.updateError?.let { err ->
                        Text("Update check: $err", style = MaterialTheme.typography.labelSmall, color = c.muted)
                    }

                    ToggleRow(
                        title = "Restore window size and position on startup",
                        checked = s.restoreWindowBounds,
                        onCheckedChange = { viewModel.onIntent(SettingsIntent.SetRestoreBounds(it)) }
                    )
                    ToggleRow(
                        title = "Check for updates on startup",
                        checked = s.checkUpdatesOnStartup,
                        onCheckedChange = { viewModel.onIntent(SettingsIntent.SetCheckUpdates(it)) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { openUrl(AppVersion.WEBSITE_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.paper),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Official Website") }
                        Button(
                            onClick = { openUrl(AppVersion.REPO_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.surfaceHigh, contentColor = c.paper),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("GitHub Repository") }
                    }

                    Text(
                        "Moviebox PC uses the TMDB API for catalog metadata (not endorsed or certified by TMDB), in-app web players for streaming sources, and Internet Archive public-domain collections. Third-party players may require their own network access and are provided by their respective owners.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = MovieboxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = c.dim)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = c.cyanInk, checkedTrackColor = c.cyan)
        )
    }
}

private fun openUrl(url: String) {
    runCatching {
        val uri = URI(url)
        if (uri.scheme == "https" || uri.scheme == "http") {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(uri)
            }
        }
    }
}
