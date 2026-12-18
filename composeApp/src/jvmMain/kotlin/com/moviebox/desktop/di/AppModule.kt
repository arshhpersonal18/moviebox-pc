package com.moviebox.desktop.di

import com.moviebox.desktop.core.database.HistoryDao
import com.moviebox.desktop.core.database.MovieboxDatabase
import com.moviebox.desktop.core.database.SearchHistoryDao
import com.moviebox.desktop.core.database.SettingsDao
import com.moviebox.desktop.core.database.WatchlistDao
import com.moviebox.desktop.core.network.HttpClientFactory
import com.moviebox.desktop.core.network.TmdbCredentialProvider
import com.moviebox.desktop.core.network.api.GitHubReleaseApi
import com.moviebox.desktop.core.network.api.InternetArchiveApi
import com.moviebox.desktop.core.network.api.TmdbApi
import com.moviebox.desktop.core.playback.PlaybackEngine
import com.moviebox.desktop.core.playback.libvlc.LibVlcPlaybackEngine
import com.moviebox.desktop.data.CatalogRepository
import com.moviebox.desktop.data.CatalogRepositoryImpl
import com.moviebox.desktop.data.HistoryRepository
import com.moviebox.desktop.data.HistoryRepositoryImpl
import com.moviebox.desktop.data.LibraryRepository
import com.moviebox.desktop.data.LibraryRepositoryImpl
import com.moviebox.desktop.data.SettingsRepository
import com.moviebox.desktop.data.SettingsRepositoryImpl
import com.moviebox.desktop.data.UpdateRepository
import com.moviebox.desktop.data.UpdateRepositoryImpl
import com.moviebox.desktop.feature.details.DetailsViewModel
import com.moviebox.desktop.feature.discover.DiscoverViewModel
import com.moviebox.desktop.feature.home.HomeViewModel
import com.moviebox.desktop.feature.library.LibraryViewModel
import com.moviebox.desktop.feature.player.PlayerViewModel
import com.moviebox.desktop.feature.search.SearchViewModel
import com.moviebox.desktop.feature.settings.SettingsViewModel
import kotlinx.coroutines.runBlocking
import org.koin.dsl.module

val appModule = module {
    single { HttpClientFactory.create() }
    single { MovieboxDatabase() }
    single { WatchlistDao(get()) }
    single { HistoryDao(get()) }
    single { SearchHistoryDao(get()) }
    single { SettingsDao(get()) }

    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single {
        val settingsRepo: SettingsRepository = get()
        TmdbCredentialProvider(persistedKeyProvider = { runBlocking { settingsRepo.getTmdbApiKey() } })
    }

    single { TmdbApi(get(), get()) }
    single { InternetArchiveApi(get()) }
    single { GitHubReleaseApi(get()) }

    single<CatalogRepository> { CatalogRepositoryImpl(get(), get()) }
    single<LibraryRepository> { LibraryRepositoryImpl(get()) }
    single<HistoryRepository> { HistoryRepositoryImpl(get(), get()) }
    single<UpdateRepository> { UpdateRepositoryImpl(get()) }

    single<PlaybackEngine> { LibVlcPlaybackEngine() }

    single { HomeViewModel(get(), get(), get()) }
    single { DiscoverViewModel(get()) }
    single { SearchViewModel(get(), get()) }
    factory { DetailsViewModel(get(), get(), get()) }
    single { LibraryViewModel(get(), get(), get()) }
    single { PlayerViewModel(get(), get(), get()) }
    single { SettingsViewModel(get(), get()) }
}
