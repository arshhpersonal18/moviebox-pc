package com.moviebox.desktop.core.playback.libvlc

import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.playback.MediaTrack
import com.moviebox.desktop.core.playback.PlaybackCapabilities
import com.moviebox.desktop.core.playback.PlaybackEngine
import com.moviebox.desktop.core.playback.PlaybackError
import com.moviebox.desktop.core.playback.PlaybackState
import com.moviebox.desktop.core.playback.PlaybackStatus
import com.sun.jna.NativeLibrary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import uk.co.caprica.vlcj.binding.lib.LibC
import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery
import uk.co.caprica.vlcj.factory.discovery.strategy.NativeDiscoveryStrategy
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.component.EmbeddedMediaPlayerComponent
import java.awt.Color
import java.awt.Component
import java.io.File
import java.util.concurrent.TimeUnit

class LibVlcPlaybackEngine : PlaybackEngine {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var playerComponent: EmbeddedMediaPlayerComponent? = null
    private var pendingStartPositionMs: Long = 0L
    private var engineAvailable: Boolean = false

    init {
        engineAvailable = initLibVlc()
        _state.update {
            it.copy(
                capabilities = if (engineAvailable) {
                    PlaybackCapabilities(
                        isEngineAvailable = true,
                        canSeek = true,
                        canChangeSpeed = true,
                        canSelectAudioTrack = true,
                        canSelectSubtitleTrack = true,
                        canControlVolume = true
                    )
                } else {
                    PlaybackCapabilities(isEngineAvailable = false)
                }
            )
        }
    }

    private fun initLibVlc(): Boolean {
        return runCatching {
            val candidateDirs = findVlcCandidateDirs()
            candidateDirs.forEach { dir ->
                NativeLibrary.addSearchPath("libvlc", dir)
            }
            val strategy = ExplicitVlcDiscoveryStrategy(candidateDirs)
            val found = NativeDiscovery(strategy).discover()
            if (!found) return false

            val comp = EmbeddedMediaPlayerComponent()
            comp.background = Color.BLACK
            comp.videoSurfaceComponent().background = Color.BLACK
            comp.mediaPlayer().events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
                    _state.update {
                        it.copy(
                            status = if (newCache < 100f && it.status != PlaybackStatus.PLAYING) {
                                PlaybackStatus.BUFFERING
                            } else it.status,
                            bufferingPercent = newCache
                        )
                    }
                }

                override fun playing(mediaPlayer: MediaPlayer) {
                    val seekTarget = pendingStartPositionMs
                    pendingStartPositionMs = 0L
                    if (seekTarget > 2_000L) {
                        runCatching { mediaPlayer.controls().setTime(seekTarget) }
                    }
                    refreshTracks(mediaPlayer)
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.PLAYING,
                            error = null,
                            durationMs = mediaPlayer.status().length().coerceAtLeast(0L)
                        )
                    }
                }

                override fun paused(mediaPlayer: MediaPlayer) {
                    _state.update { it.copy(status = PlaybackStatus.PAUSED) }
                }

                override fun stopped(mediaPlayer: MediaPlayer) {
                    _state.update {
                        if (it.status == PlaybackStatus.ERROR) it
                        else it.copy(status = PlaybackStatus.IDLE)
                    }
                }

                override fun finished(mediaPlayer: MediaPlayer) {
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.ENDED,
                            positionMs = it.durationMs
                        )
                    }
                }

                override fun timeChanged(mediaPlayer: MediaPlayer, newTime: Long) {
                    _state.update {
                        it.copy(
                            positionMs = newTime.coerceAtLeast(0L),
                            durationMs = mediaPlayer.status().length().coerceAtLeast(it.durationMs)
                        )
                    }
                }

                override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
                    _state.update { it.copy(durationMs = newLength.coerceAtLeast(0L)) }
                }

                override fun error(mediaPlayer: MediaPlayer) {
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            error = PlaybackError.PlaybackFailed(
                                "Unable to play this media stream. Check the file format or network connection."
                            )
                        )
                    }
                }
            })
            playerComponent = comp
            true
        }.getOrElse { false }
    }

    private fun findVlcCandidateDirs(): List<String> {
        val candidates = LinkedHashSet<String>()

        fun add(dir: String?) {
            if (dir.isNullOrBlank()) return
            val file = File(dir)
            if (file.isDirectory && File(file, "libvlc.dll").isFile) {
                candidates.add(file.absolutePath)
            }
        }

        add(System.getProperty("moviebox.vlc.dir"))
        add(System.getenv("VLC_HOME"))
        System.getenv("VLC_PLUGIN_PATH")?.let { pluginPath ->
            val pluginDir = File(pluginPath)
            if (pluginDir.name.equals("plugins", ignoreCase = true)) {
                add(pluginDir.parent)
            } else {
                add(pluginPath)
            }
        }
        add(findVlcInstallDirFromRegistry())

        val programFiles = System.getenv("ProgramFiles")
        val programFilesX86 = System.getenv("ProgramFiles(x86)")
        if (programFiles != null) add(File(programFiles, "VideoLAN\\VLC").absolutePath)
        if (programFilesX86 != null) add(File(programFilesX86, "VideoLAN\\VLC").absolutePath)
        add(File(System.getProperty("user.dir"), "vlc").absolutePath)
        add(System.getProperty("compose.application.resources.dir")?.let { File(it, "vlc").absolutePath })
        add(System.getProperty("jpackage.app-path")?.let { File(File(it).parentFile, "vlc").absolutePath })
        add("C:\\Program Files\\VideoLAN\\VLC")
        add("C:\\Program Files (x86)\\VideoLAN\\VLC")

        return candidates.toList()
    }

    private fun findVlcInstallDirFromRegistry(): String? = runCatching {
        val process = ProcessBuilder("reg", "query", "HKLM\\SOFTWARE\\VideoLAN\\VLC", "/v", "InstallDir")
            .redirectErrorStream(true)
            .start()
        try {
            if (!process.waitFor(1500L, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly()
                return@runCatching null
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }
            Regex("""InstallDir\s+REG_SZ\s+(.+)""").find(output)?.groupValues?.getOrNull(1)?.trim()
        } finally {
            process.destroy()
        }
    }.getOrNull()

    private class ExplicitVlcDiscoveryStrategy(
        private val candidateDirs: List<String>
    ) : NativeDiscoveryStrategy {
        override fun supported(): Boolean = candidateDirs.isNotEmpty()

        override fun discover(): String? = candidateDirs.firstOrNull()

        override fun onFound(foundPath: String): Boolean = true

        override fun onSetPluginPath(discoveredPath: String): Boolean {
            val base = File(discoveredPath)
            val pluginDir = listOf(File(base, "plugins"), File(File(base, "vlc"), "plugins"))
                .firstOrNull { it.isDirectory } ?: return false
            return LibC.INSTANCE._putenv("VLC_PLUGIN_PATH=${pluginDir.absolutePath}") == 0
        }
    }

    private fun refreshTracks(mp: MediaPlayer) {
        val audio = runCatching {
            mp.audio().trackDescriptions().map { MediaTrack(it.id(), it.description() ?: "Audio ${it.id()}") }
        }.getOrDefault(emptyList())
        val subs = runCatching {
            mp.subpictures().trackDescriptions().map { MediaTrack(it.id(), it.description() ?: "Track ${it.id()}") }
        }.getOrDefault(emptyList())
        val currentAudio = runCatching<Int?> { mp.audio().track() }.getOrNull()
        val currentSub = runCatching<Int?> { mp.subpictures().track() }.getOrNull()
        _state.update {
            it.copy(
                audioTracks = audio,
                selectedAudioTrackId = currentAudio,
                subtitleTracks = subs,
                selectedSubtitleTrackId = currentSub
            )
        }
    }

    override fun videoSurface(): Component? = playerComponent

    override fun load(source: PlayableSource, startPositionMs: Long) {
        pendingStartPositionMs = startPositionMs
        if (!engineAvailable || playerComponent == null) {
            _state.update {
                it.copy(
                    source = source,
                    status = PlaybackStatus.ERROR,
                    error = PlaybackError.EngineUnavailable(
                        "LibVLC 64-bit runtime was not found on this PC. Install VLC 64-bit (VideoLAN) to enable native playback."
                    )
                )
            }
            return
        }

        _state.update {
            it.copy(
                source = source,
                status = PlaybackStatus.LOADING,
                positionMs = startPositionMs,
                durationMs = 0L,
                error = null,
                audioTracks = emptyList(),
                subtitleTracks = emptyList()
            )
        }

        runCatching {
            val mp = playerComponent?.mediaPlayer() ?: return
            mp.audio().setVolume(_state.value.volume)
            mp.controls().setRate(_state.value.playbackSpeed)
            mp.media().play(source.uri)
        }.onFailure { err ->
            _state.update {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    error = PlaybackError.MediaLoadFailed(err.message ?: "Failed to load media.")
                )
            }
        }
    }

    override fun play() {
        playerComponent?.mediaPlayer()?.controls()?.play()
    }

    override fun pause() {
        playerComponent?.mediaPlayer()?.controls()?.pause()
    }

    override fun togglePlayPause() {
        val mp = playerComponent?.mediaPlayer() ?: return
        if (mp.status().isPlaying) mp.controls().pause() else mp.controls().play()
    }

    override fun seekTo(positionMs: Long) {
        val mp = playerComponent?.mediaPlayer() ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(positionMs))
        mp.controls().setTime(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    override fun seekBy(deltaMs: Long) {
        seekTo(_state.value.positionMs + deltaMs)
    }

    override fun setVolume(volume: Int) {
        val clamped = volume.coerceIn(0, 100)
        playerComponent?.mediaPlayer()?.audio()?.setVolume(clamped)
        _state.update { it.copy(volume = clamped) }
    }

    override fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.5f)
        playerComponent?.mediaPlayer()?.controls()?.setRate(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    override fun selectAudioTrack(trackId: Int) {
        playerComponent?.mediaPlayer()?.audio()?.setTrack(trackId)
        _state.update { it.copy(selectedAudioTrackId = trackId) }
    }

    override fun selectSubtitleTrack(trackId: Int) {
        playerComponent?.mediaPlayer()?.subpictures()?.setTrack(trackId)
        _state.update { it.copy(selectedSubtitleTrackId = trackId) }
    }

    override fun retry() {
        val src = _state.value.source ?: return
        load(src, _state.value.positionMs)
    }

    override fun stop() {
        runCatching { playerComponent?.mediaPlayer()?.controls()?.stop() }
        _state.update { it.copy(status = PlaybackStatus.IDLE) }
    }

    override fun release() {
        runCatching {
            playerComponent?.mediaPlayer()?.controls()?.stop()
            playerComponent?.release()
        }
        playerComponent = null
    }
}
