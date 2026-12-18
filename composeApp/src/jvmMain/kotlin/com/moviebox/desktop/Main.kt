package com.moviebox.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import com.moviebox.desktop.core.designsystem.MovieboxLogo
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.model.AppPaths
import com.moviebox.desktop.core.model.AppSettings
import com.moviebox.desktop.core.model.AppVersion
import com.moviebox.desktop.core.playback.PlaybackEngine
import com.moviebox.desktop.data.SettingsRepository
import com.moviebox.desktop.di.appModule
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.getKoin
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() {
    val koinApp = startKoin {
        modules(appModule)
    }
    val settingsRepo: SettingsRepository = koinApp.koin.get()
    val playbackEngine: PlaybackEngine = koinApp.koin.get()
    runBlocking { settingsRepo.load() }
    val savedBounds = runBlocking { settingsRepo.getWindowBounds() }

    application {
        val settings by settingsRepo.settings.collectAsState(initial = AppSettings())
        val windowState = rememberWindowState(
            placement = if (savedBounds?.maximized == true) WindowPlacement.Maximized else WindowPlacement.Floating,
            position = if (savedBounds != null && settings.restoreWindowBounds) {
                WindowPosition(savedBounds.x.dp, savedBounds.y.dp)
            } else {
                WindowPosition.Aligned(Alignment.Center)
            },
            size = if (savedBounds != null && settings.restoreWindowBounds) {
                DpSize(savedBounds.width.dp, savedBounds.height.dp)
            } else {
                DpSize(1280.dp, 800.dp)
            }
        )
        var isFullscreen by remember { mutableStateOf(false) }

        val iconBitmap = remember {
            runCatching {
                val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("Moviebox.ico")
                stream?.use { ImageIO.read(it) }
            }.getOrNull()
        }

        setSingletonImageLoaderFactory { ctx ->
            ImageLoader.Builder(ctx)
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(ctx, 0.20)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(AppPaths.cacheDir.toOkioPath())
                        .maxSizeBytes(128L * 1024L * 1024L)
                        .build()
                }
                .build()
        }

        Window(
            onCloseRequest = {
                runBlocking {
                    settingsRepo.saveWindowBounds(
                        x = windowState.position.x.value.toInt(),
                        y = windowState.position.y.value.toInt(),
                        width = windowState.size.width.value.toInt(),
                        height = windowState.size.height.value.toInt(),
                        maximized = windowState.placement == WindowPlacement.Maximized
                    )
                }
                playbackEngine.release()
                exitApplication()
            },
            state = windowState,
            title = "${AppVersion.PRODUCT_NAME} v${AppVersion.NAME}",
            undecorated = true,
            resizable = true
        ) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(1024, 680)
                iconBitmap?.let { window.iconImage = it }
            }

            LaunchedEffect(isFullscreen) {
                windowState.placement = if (isFullscreen) WindowPlacement.Fullscreen else WindowPlacement.Floating
            }

            MovieboxTheme(themeMode = settings.themeMode) {
                val c = MovieboxTheme.colors
                Column(modifier = Modifier.fillMaxSize().background(c.ink)) {
                    if (!isFullscreen) {
                        WindowDraggableArea {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .background(c.inkDeep)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MovieboxLogo(size = 18)
                                    Text(
                                        text = "${AppVersion.PRODUCT_NAME} v${AppVersion.NAME}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.dim
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    WindowControlBtn(
                                        icon = Icons.Filled.Minimize,
                                        desc = "Minimize",
                                        onClick = { windowState.isMinimized = true }
                                    )
                                    WindowControlBtn(
                                        icon = Icons.Filled.CropSquare,
                                        desc = "Maximize",
                                        onClick = {
                                            windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                                                WindowPlacement.Floating
                                            } else {
                                                WindowPlacement.Maximized
                                            }
                                        }
                                    )
                                    WindowControlBtn(
                                        icon = Icons.Filled.Close,
                                        desc = "Close",
                                        isClose = true,
                                        onClick = {
                                            runBlocking {
                                                settingsRepo.saveWindowBounds(
                                                    x = windowState.position.x.value.toInt(),
                                                    y = windowState.position.y.value.toInt(),
                                                    width = windowState.size.width.value.toInt(),
                                                    height = windowState.size.height.value.toInt(),
                                                    maximized = windowState.placement == WindowPlacement.Maximized
                                                )
                                            }
                                            getKoin().get<PlaybackEngine>().release()
                                            exitApplication()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        MovieboxDesktopApp(
                            onFullscreenChanged = { isFullscreen = it }
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun WindowControlBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    isClose: Boolean = false,
    onClick: () -> Unit
) {
    val c = MovieboxTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (isClose) c.danger else c.dim,
            modifier = Modifier.size(16.dp)
        )
    }
}
