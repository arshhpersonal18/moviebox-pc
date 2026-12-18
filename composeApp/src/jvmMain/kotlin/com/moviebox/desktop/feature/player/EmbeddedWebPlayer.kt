package com.moviebox.desktop.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.moviebox.desktop.core.designsystem.GlassLevel
import com.moviebox.desktop.core.designsystem.GlassSurface
import com.moviebox.desktop.core.designsystem.MovieboxTheme
import com.moviebox.desktop.core.model.AppPaths
import me.friwi.jcefmaven.CefAppBuilder
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter
import org.cef.CefApp
import org.cef.CefClient
import org.cef.CefSettings
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandler
import org.cef.handler.CefLoadHandlerAdapter
import java.awt.BorderLayout
import java.awt.Color as AwtColor
import java.awt.Desktop
import java.awt.Dimension
import java.io.File
import java.net.URI
import javax.swing.JPanel
import javax.swing.SwingUtilities

private object JcefRuntime {
    @Volatile
    private var instance: CefApp? = null
    private val lock = Any()

    fun app(): CefApp {
        instance?.let { return it }
        synchronized(lock) {
            instance?.let { return it }
            val installDir = File(AppPaths.baseDir, "jcef-bundle").apply { mkdirs() }
            val builder = CefAppBuilder()
            builder.setInstallDir(installDir)
            builder.getCefSettings().windowless_rendering_enabled = false
            builder.getCefSettings().log_severity = CefSettings.LogSeverity.LOGSEVERITY_WARNING
            builder.addJcefArgs(
                "--autoplay-policy=no-user-gesture-required",
                "--disable-features=CalculateNativeWinOcclusion"
            )
            builder.setAppHandler(object : MavenCefAppHandlerAdapter() {
                override fun onContextInitialized() = Unit
            })
            val created = builder.build()
            instance = created
            return created
        }
    }
}

private class JcefHost {
    val panel: JPanel = object : JPanel(BorderLayout()) {
        override fun getPreferredSize(): Dimension = Dimension(960, 540)
        override fun getMinimumSize(): Dimension = Dimension(320, 180)
    }.apply {
        background = AwtColor.BLACK
    }

    @Volatile
    var onLoadingChanged: (Boolean) -> Unit = {}

    @Volatile
    var onError: (String) -> Unit = {}

    private val lock = Any()
    private var client: CefClient? = null
    private var browser: CefBrowser? = null
    private var created = false
    private var disposed = false
    private var pendingUrl: String = "about:blank"

    fun load(url: String) {
        synchronized(lock) {
            if (disposed) return
            pendingUrl = url
            val existing = browser
            if (existing != null) {
                SwingUtilities.invokeLater {
                    if (!disposed) {
                        notifyLoading(true)
                        runCatching { existing.loadURL(url) }
                    }
                }
                return
            }
            if (created) return
            created = true
        }
        notifyLoading(true)
        Thread({
            try {
                val app = JcefRuntime.app()
                val newClient = app.createClient()
                newClient.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
                    override fun onBeforePopup(
                        browser: CefBrowser?,
                        frame: CefFrame?,
                        targetUrl: String?,
                        targetFrameName: String?
                    ): Boolean = true
                })
                newClient.addDisplayHandler(object : CefDisplayHandlerAdapter() {
                    override fun onTitleChange(browser: CefBrowser?, title: String?) = Unit
                })
                newClient.addLoadHandler(object : CefLoadHandlerAdapter() {
                    override fun onLoadingStateChange(
                        browser: CefBrowser?,
                        isLoading: Boolean,
                        canGoBack: Boolean,
                        canGoForward: Boolean
                    ) {
                        if (!isLoading) notifyLoading(false)
                    }

                    override fun onLoadEnd(browser: CefBrowser?, frame: CefFrame?, httpStatusCode: Int) {
                        if (frame != null && frame.isMain) notifyLoading(false)
                    }

                    override fun onLoadError(
                        browser: CefBrowser?,
                        frame: CefFrame?,
                        errorCode: CefLoadHandler.ErrorCode?,
                        errorText: String?,
                        failedUrl: String?
                    ) {
                        if (frame != null && frame.isMain && errorCode?.name != "ERR_ABORTED") {
                            notifyError("Embedded player could not load this source (${errorText ?: errorCode?.name ?: "network error"}).")
                        }
                    }
                })

                val newBrowser = newClient.createBrowser("about:blank", false, false)
                var stale = false
                synchronized(lock) {
                    if (disposed) {
                        stale = true
                    } else {
                        client = newClient
                        browser = newBrowser
                    }
                }
                if (stale) {
                    runCatching { newBrowser.close(true) }
                    runCatching { newClient.dispose() }
                } else {
                    SwingUtilities.invokeLater {
                        synchronized(lock) {
                            if (disposed) return@invokeLater
                            val component = newBrowser.uiComponent
                            panel.removeAll()
                            panel.add(component, BorderLayout.CENTER)
                            panel.revalidate()
                            panel.repaint()
                            runCatching { newBrowser.setFocus(true) }
                            val target = pendingUrl
                            target.takeIf { it.isNotBlank() }?.let { runCatching { newBrowser.loadURL(it) } }
                        }
                    }
                }
            } catch (t: Throwable) {
                notifyError("Embedded browser unavailable: ${t.message ?: t.javaClass.simpleName}")
            }
        }, "moviebox-jcef-browser").apply {
            isDaemon = true
            start()
        }
    }

    fun release() {
        val toClose: CefBrowser?
        val toDispose: CefClient?
        synchronized(lock) {
            if (disposed) return
            disposed = true
            toClose = browser
            toDispose = client
            browser = null
            client = null
        }
        SwingUtilities.invokeLater {
            runCatching { panel.removeAll() }
            runCatching { toClose?.close(true) }
            runCatching { toDispose?.dispose() }
        }
    }

    private fun notifyLoading(loading: Boolean) {
        SwingUtilities.invokeLater { onLoadingChanged(loading) }
    }

    private fun notifyError(message: String) {
        SwingUtilities.invokeLater { onError(message) }
    }
}

@Composable
fun EmbeddedWebPlayer(
    url: String,
    onLoadingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MovieboxTheme.colors
    var error by remember(url) { mutableStateOf<String?>(null) }
    var retryKey by remember(url) { mutableStateOf(0) }

    if (error != null) {
        Box(
            modifier = modifier.background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(level = GlassLevel.PROMINENT, shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Web player unavailable", style = MaterialTheme.typography.titleLarge, color = c.paper)
                    Text(
                        error ?: "The embedded source could not be loaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                error = null
                                retryKey += 1
                                onLoadingChanged(true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Retry")
                        }
                        OutlinedButton(
                            onClick = { openExternalUrl(url) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Open in Browser", color = c.paper)
                        }
                    }
                    Text(
                        "You can also switch to another streaming source from the bar below.",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.muted
                    )
                }
            }
        }
        return
    }

    key(url, retryKey) {
        val host = remember { JcefHost() }
        SideEffect {
            host.onLoadingChanged = onLoadingChanged
            host.onError = { message ->
                error = message
                onLoadingChanged(false)
            }
        }
        DisposableEffect(host) {
            onDispose {
                host.release()
            }
        }
        LaunchedEffect(host) {
            onLoadingChanged(true)
            host.load(url)
        }
        SwingPanel(
            background = Color.Black,
            factory = { host.panel },
            modifier = modifier
        )
    }
}

fun openExternalUrl(url: String) {
    runCatching {
        val uri = URI(url)
        if (uri.scheme == "https" || uri.scheme == "http") {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(uri)
            }
        }
    }
}
