package com.moviebox.desktop.feature.settings

import com.moviebox.desktop.core.model.AppReleaseInfo
import com.moviebox.desktop.core.model.AppSettings
import com.moviebox.desktop.core.model.ThemeMode
import com.moviebox.desktop.core.model.UiEffect
import com.moviebox.desktop.core.model.UiIntent
import com.moviebox.desktop.core.model.UiState

data class SettingsState(
    val settings: AppSettings = AppSettings(),
    val tmdbKeyInput: String = "",
    val cacheSizeMb: Double = 0.0,
    val checkingUpdate: Boolean = false,
    val latestRelease: AppReleaseInfo? = null,
    val updateError: String? = null
) : UiState

sealed interface SettingsIntent : UiIntent {
    data object Init : SettingsIntent
    data class SetTheme(val mode: ThemeMode) : SettingsIntent
    data class SetDefaultVolume(val volume: Int) : SettingsIntent
    data class SetDefaultSpeed(val speed: Float) : SettingsIntent
    data class SetSubtitleLanguage(val lang: String) : SettingsIntent
    data class SetAudioLanguage(val lang: String) : SettingsIntent
    data class SetStartFullscreen(val enabled: Boolean) : SettingsIntent
    data class SetRestoreBounds(val enabled: Boolean) : SettingsIntent
    data class SetCheckUpdates(val enabled: Boolean) : SettingsIntent
    data class UpdateTmdbKeyInput(val key: String) : SettingsIntent
    data object SaveTmdbKey : SettingsIntent
    data object ClearCache : SettingsIntent
    data object CheckForUpdates : SettingsIntent
}

sealed interface SettingsEffect : UiEffect {
    data class ShowMessage(val message: String) : SettingsEffect
}
