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
import com.moviebox.desktop.core.model.AppVersion
import com.moviebox.desktop.core.playback.PlaybackEngine
import com.moviebox.desktop.data.SettingsRepository
import com.moviebox.desktop.data.WindowBounds
import com.moviebox.desktop.di.appModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toOkioPath
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.getKoin
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import javax.imageio.ImageIO

fun main() {
    val koinApp = startKoin {
        modules(appModule)
    }
    val settingsRepo: SettingsRepository = koinApp.koin.get()
    runBlocking { settingsRepo.load() }
    val initialSettings = runBlocking { settingsRepo.settings.first() }
    val savedBounds = runBlocking { settingsRepo.getWindowBounds() }

    application {
        val workArea = remember { screenWorkArea() }
        val settings by settingsRepo.settings.collectAsState(initial = initialSettings)
        val (initialPosition, initialSize) = remember(workArea, savedBounds, settings.restoreWindowBounds) {
            safeWindowBounds(workArea, savedBounds, settings.restoreWindowBounds)
        }
        val windowState = rememberWindowState(
            placement = if (savedBounds?.maximized == true) WindowPlacement.Maximized else WindowPlacement.Floating,
            position = initialPosition,
            size = initialSize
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
                koinApp.koin.getOrNull<PlaybackEngine>()?.release()
                exitApplication()
            },
            state = windowState,
            title = "${AppVersion.PRODUCT_NAME} v${AppVersion.NAME}",
            undecorated = true,
            resizable = true
        ) {
            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(900, 560)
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
                                            getKoin().getOrNull<PlaybackEngine>()?.release()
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

private fun screenWorkArea(): Rectangle {
    val env = GraphicsEnvironment.getLocalGraphicsEnvironment()
    return runCatching { env.maximumWindowBounds }.getOrElse {
        runCatching { env.defaultScreenDevice.defaultConfiguration.bounds }.getOrNull()
            ?: Rectangle(0, 0, 1280, 800)
    }
}

private fun safeWindowBounds(
    workArea: Rectangle,
    saved: WindowBounds?,
    restoreBounds: Boolean
): Pair<WindowPosition, DpSize> {
    val areaX = workArea.x
    val areaY = workArea.y
    val areaW = workArea.width.coerceAtLeast(320)
    val areaH = workArea.height.coerceAtLeast(240)
    val margin = 8
    val maxW = (areaW - margin * 2).coerceAtLeast(320)
    val maxH = (areaH - margin * 2).coerceAtLeast(240)

    val useSaved = restoreBounds && saved != null
    val preferredW = if (useSaved) saved!!.width else 1280
    val preferredH = if (useSaved) saved!!.height else 800
    val width = preferredW.coerceIn(minOf(960, maxW), maxW)
    val height = preferredH.coerceIn(minOf(600, maxH), maxH)

    val position = if (useSaved) {
        val minX = areaX
        val maxX = (areaX + areaW - width).coerceAtLeast(minX)
        val minY = areaY
        val maxY = (areaY + areaH - height).coerceAtLeast(minY)
        WindowPosition(
            saved!!.x.coerceIn(minX, maxX).dp,
            saved.y.coerceIn(minY, maxY).dp
        )
    } else {
        WindowPosition.Aligned(Alignment.Center)
    }
    return position to DpSize(width.dp, height.dp)
}
