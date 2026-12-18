package com.moviebox.desktop.feature.settings

import com.moviebox.desktop.core.model.AppPaths
import com.moviebox.desktop.core.model.MviViewModel
import com.moviebox.desktop.core.network.NetworkResult
import com.moviebox.desktop.data.SettingsRepository
import com.moviebox.desktop.data.UpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val settingsRepo: SettingsRepository,
    private val updateRepo: UpdateRepository
) : MviViewModel<SettingsState, SettingsIntent, SettingsEffect>(SettingsState()) {

    init {
        scope.launch {
            settingsRepo.settings.collect { s ->
                setState { copy(settings = s) }
            }
        }
        onIntent(SettingsIntent.Init)
    }

    override fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.Init -> scope.launch {
                settingsRepo.load()
                val key = settingsRepo.getTmdbApiKey().orEmpty()
                val cacheMb = computeCacheSizeMb()
                setState { copy(tmdbKeyInput = key, cacheSizeMb = cacheMb) }
                if (state.value.settings.checkUpdatesOnStartup) {
                    checkUpdates()
                }
            }
            is SettingsIntent.SetTheme -> scope.launch { settingsRepo.setThemeMode(intent.mode) }
            is SettingsIntent.SetDefaultVolume -> scope.launch { settingsRepo.setDefaultVolume(intent.volume) }
            is SettingsIntent.SetDefaultSpeed -> scope.launch { settingsRepo.setDefaultSpeed(intent.speed) }
            is SettingsIntent.SetSubtitleLanguage -> scope.launch { settingsRepo.setSubtitleLanguage(intent.lang) }
            is SettingsIntent.SetAudioLanguage -> scope.launch { settingsRepo.setAudioLanguage(intent.lang) }
            is SettingsIntent.SetStartFullscreen -> scope.launch { settingsRepo.setStartFullscreen(intent.enabled) }
            is SettingsIntent.SetRestoreBounds -> scope.launch { settingsRepo.setRestoreWindowBounds(intent.enabled) }
            is SettingsIntent.SetCheckUpdates -> scope.launch { settingsRepo.setCheckUpdatesOnStartup(intent.enabled) }
            is SettingsIntent.UpdateTmdbKeyInput -> setState { copy(tmdbKeyInput = intent.key) }
            SettingsIntent.SaveTmdbKey -> scope.launch {
                settingsRepo.setTmdbApiKey(state.value.tmdbKeyInput)
                sendEffect(SettingsEffect.ShowMessage("TMDB API key saved locally"))
            }
            SettingsIntent.ClearCache -> scope.launch {
                withContext(Dispatchers.IO) {
                    AppPaths.cacheDir.deleteRecursively()
                    AppPaths.cacheDir.mkdirs()
                }
                setState { copy(cacheSizeMb = 0.0) }
                sendEffect(SettingsEffect.ShowMessage("Image cache cleared"))
            }
            SettingsIntent.CheckForUpdates -> scope.launch { checkUpdates() }
        }
    }

    private suspend fun checkUpdates() {
        setState { copy(checkingUpdate = true, updateError = null) }
        when (val res = updateRepo.checkLatestRelease()) {
            is NetworkResult.Success -> setState {
                copy(checkingUpdate = false, latestRelease = res.data)
            }
            is NetworkResult.Failure -> setState {
                copy(checkingUpdate = false, updateError = res.error.userMessage())
            }
        }
    }

    private suspend fun computeCacheSizeMb(): Double = withContext(Dispatchers.IO) {
        val bytes = AppPaths.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        bytes / (1024.0 * 1024.0)
    }
}
