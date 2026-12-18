package com.moviebox.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.EaseOutExpo
import com.moviebox.desktop.core.designsystem.GlassLevel
import com.moviebox.desktop.core.designsystem.GlassSurface
import com.moviebox.desktop.core.designsystem.MovieboxLogo
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.model.AppVersion
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.MediaType
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.feature.details.DetailsScreen
import com.moviebox.desktop.feature.details.DetailsViewModel
import com.moviebox.desktop.feature.discover.DiscoverScreen
import com.moviebox.desktop.feature.discover.DiscoverViewModel
import com.moviebox.desktop.feature.home.HomeScreen
import com.moviebox.desktop.feature.home.HomeViewModel
import com.moviebox.desktop.feature.library.LibraryIntent
import com.moviebox.desktop.feature.library.LibraryScreen
import com.moviebox.desktop.feature.library.LibraryTab
import com.moviebox.desktop.feature.library.LibraryViewModel
import com.moviebox.desktop.feature.player.PlayerIntent
import com.moviebox.desktop.feature.player.PlayerScreen
import com.moviebox.desktop.feature.player.PlayerViewModel
import com.moviebox.desktop.feature.search.SearchScreen
import com.moviebox.desktop.feature.search.SearchViewModel
import com.moviebox.desktop.feature.settings.SettingsScreen
import com.moviebox.desktop.feature.settings.SettingsViewModel
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import org.koin.java.KoinJavaComponent.getKoin
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser

sealed class DesktopRoute(val id: String) {
    data object Home : DesktopRoute("home")
    data object Discover : DesktopRoute("discover")
    data object Search : DesktopRoute("search")
    data object Library : DesktopRoute("library")
    data object Settings : DesktopRoute("settings")
    data class Details(val type: MediaType, val mediaId: Int) : DesktopRoute("details:${type.apiValue}:$mediaId")
    data class Player(
        val source: PlayableSource,
        val resumeMs: Long = 0L,
        val linkedItem: MediaItem? = null
    ) : DesktopRoute("player:${source.sourceId}")
}

private data class RailDestination(
    val route: DesktopRoute,
    val label: String,
    val iconOn: ImageVector,
    val iconOff: ImageVector
)

private val railItems = listOf(
    RailDestination(DesktopRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    RailDestination(DesktopRoute.Discover, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    RailDestination(DesktopRoute.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    RailDestination(DesktopRoute.Library, "My Library", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    RailDestination(DesktopRoute.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun MovieboxDesktopApp(
    onFullscreenChanged: (Boolean) -> Unit
) {
    val c = MovieboxTheme.colors
    val backstack = remember { mutableStateListOf<DesktopRoute>(DesktopRoute.Home) }
    var activeTab by remember { mutableStateOf<DesktopRoute>(DesktopRoute.Home) }
    val current = backstack.last()
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showBootOverlay by remember { mutableStateOf(true) }
    val bootProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        bootProgress.animateTo(1f, tween(1150, easing = FastOutSlowInEasing))
        delay(220)
        showBootOverlay = false
    }

    val homeVm: HomeViewModel = koinInject()
    val discoverVm: DiscoverViewModel = koinInject()
    val searchVm: SearchViewModel = koinInject()
    val libraryVm: LibraryViewModel = koinInject()
    val settingsVm: SettingsViewModel = koinInject()

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600)
            toastMessage = null
        }
    }

    fun push(route: DesktopRoute) {
        if (backstack.lastOrNull() != route) backstack.add(route)
    }

    fun pop() {
        if (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
    }

    fun switchTab(route: DesktopRoute) {
        activeTab = route
        backstack.clear()
        backstack.add(route)
    }

    fun openPlayer(source: PlayableSource, resumeMs: Long = 0L, linkedItem: MediaItem? = null) {
        getKoin().get<PlayerViewModel>().onIntent(PlayerIntent.Open(source, resumeMs, linkedItem))
        push(DesktopRoute.Player(source, resumeMs, linkedItem))
    }

    fun pickLocalVideo(linkedItem: MediaItem? = null) {
        val dialog = FileDialog(null as Frame?, "Select Video File", FileDialog.LOAD)
        dialog.setFilenameFilter { _, name ->
            val ext = name.substringAfterLast('.', "").lowercase()
            ext in setOf("mp4", "mkv", "avi", "mov", "webm", "m4v", "ts")
        }
        dialog.isVisible = true
        val dir = dialog.directory
        val file = dialog.file
        if (dir != null && file != null) {
            val f = File(dir, file)
            val src = PlayableSource.LocalFile(
                sourceId = "local:${f.absolutePath.hashCode()}",
                title = linkedItem?.title ?: f.nameWithoutExtension,
                uri = f.absolutePath,
                fileSizeBytes = f.length()
            )
            openPlayer(src, 0L, linkedItem)
        }
    }

    fun pickLocalFolder() {
        val chooser = JFileChooser().apply {
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            dialogTitle = "Select Local Media Folder"
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val folder = chooser.selectedFile
            if (folder != null) {
                libraryVm.onIntent(LibraryIntent.ScanLocalFolder(folder))
                libraryVm.onIntent(LibraryIntent.SelectTab(LibraryTab.LOCAL_MEDIA))
                switchTab(DesktopRoute.Library)
            }
        }
    }

    val showSidebar = current !is DesktopRoute.Player

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ink)
            .onPreviewKeyEvent { ev ->
                if (current !is DesktopRoute.Player && ev.isCtrlPressed) {
                    when (ev.key) {
                        Key.F -> { switchTab(DesktopRoute.Search); true }
                        Key.One -> { switchTab(DesktopRoute.Home); true }
                        Key.Two -> { switchTab(DesktopRoute.Discover); true }
                        Key.Three -> { switchTab(DesktopRoute.Search); true }
                        Key.Four -> { switchTab(DesktopRoute.Library); true }
                        Key.Five -> { switchTab(DesktopRoute.Settings); true }
                        else -> false
                    }
                } else if (current !is DesktopRoute.Player && ev.key == Key.Escape && backstack.size > 1) {
                    pop()
                    true
                } else {
                    false
                }
            }
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (showSidebar) {
                Column(
                    modifier = Modifier
                        .width(214.dp)
                        .fillMaxHeight()
                        .background(c.inkDeep)
                        .border(1.dp, c.lineSoft)
                        .padding(horizontal = 12.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MovieboxLogo(size = 28)
                        Column {
                            Text("Moviebox", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.paper)
                            Text("PC v${AppVersion.NAME}", style = MaterialTheme.typography.labelSmall, color = c.cyan)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    railItems.forEach { item ->
                        val selected = activeTab.id == item.route.id && backstack.size == 1
                        val shape = RoundedCornerShape(10.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (selected) c.cyan.copy(alpha = 0.14f) else Color.Transparent)
                                .border(1.dp, if (selected) c.cyan.copy(alpha = 0.4f) else Color.Transparent, shape)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { switchTab(item.route) }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) item.iconOn else item.iconOff,
                                contentDescription = item.label,
                                tint = if (selected) c.cyan else c.muted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) c.cyan else c.dim
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (fadeIn(tween(260, easing = EaseOutExpo)) + scaleIn(
                            animationSpec = tween(280, easing = EaseOutExpo),
                            initialScale = 0.985f
                        )) togetherWith fadeOut(tween(140))
                    },
                    label = "desktop_nav"
                ) { route ->
                    when (route) {
                        is DesktopRoute.Home -> HomeScreen(
                            viewModel = homeVm,
                            onOpenDetails = { item -> push(DesktopRoute.Details(item.type, item.id)) },
                            onPlaySource = { src, resumeMs -> openPlayer(src, resumeMs) },
                            onPickLocalVideo = { pickLocalVideo() },
                            onToast = { toastMessage = it }
                        )

                        is DesktopRoute.Discover -> DiscoverScreen(
                            viewModel = discoverVm,
                            onOpenDetails = { item -> push(DesktopRoute.Details(item.type, item.id)) },
                            onPlaySource = { src -> openPlayer(src) }
                        )

                        is DesktopRoute.Search -> SearchScreen(
                            viewModel = searchVm,
                            onOpenDetails = { item -> push(DesktopRoute.Details(item.type, item.id)) }
                        )

                        is DesktopRoute.Library -> LibraryScreen(
                            viewModel = libraryVm,
                            onOpenDetails = { item -> push(DesktopRoute.Details(item.type, item.id)) },
                            onPlaySource = { src, resumeMs -> openPlayer(src, resumeMs) },
                            onPickLocalFolder = { pickLocalFolder() },
                            onPickLocalVideo = { pickLocalVideo() }
                        )

                        is DesktopRoute.Settings -> SettingsScreen(
                            viewModel = settingsVm,
                            onToast = { toastMessage = it }
                        )

                        is DesktopRoute.Details -> {
                            val detailsVm: DetailsViewModel = koinInject()
                            DetailsScreen(
                                viewModel = detailsVm,
                                type = route.type,
                                id = route.mediaId,
                                onBack = { pop() },
                                onOpenDetails = { item -> push(DesktopRoute.Details(item.type, item.id)) },
                                onPickLocalForItem = { item -> pickLocalVideo(item) },
                                onPlaySource = { src, linked -> openPlayer(src, 0L, linked) },
                                onToast = { toastMessage = it }
                            )
                        }

                        is DesktopRoute.Player -> {
                            val playerVm: PlayerViewModel = koinInject()
                            PlayerScreen(
                                viewModel = playerVm,
                                onFullscreenChanged = onFullscreenChanged,
                                onBack = { pop() }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBootOverlay,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(460)) + scaleOut(tween(460), targetScale = 1.03f),
            modifier = Modifier.fillMaxSize()
        ) {
            BootPreloader(progress = bootProgress.value)
        }

        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)
        ) {
            toastMessage?.let { msg ->
                GlassSurface(level = GlassLevel.PROMINENT, shape = RoundedCornerShape(10.dp), borderColor = c.cyan) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.paper,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BootPreloader(progress: Float) {
    val c = MovieboxTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.inkDeep, c.ink, c.inkDeep)))
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            MovieboxLogo(size = 72)
            Text(
                text = "MOVIEBOX",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
                color = c.paper
            )
            Text(
                text = "BOOTING PROJECTOR",
                style = MaterialTheme.typography.labelSmall,
                color = c.cyan
            )
            Box(
                modifier = Modifier
                    .width(260.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.line)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(c.cyan)
                )
            }
            Text(
                text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%  ·  Curating your cinema",
                style = MaterialTheme.typography.labelSmall,
                color = c.muted
            )
        }
        Text(
            text = "Movies · Series · Public Domain Cinema",
            style = MaterialTheme.typography.labelSmall,
            color = c.muted,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp)
        )
    }
}
