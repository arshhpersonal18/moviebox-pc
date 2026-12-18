# Moviebox PC v2.1.0

Moviebox PC is a native 64-bit Windows desktop application built with Kotlin, Compose Multiplatform Desktop, SQLite, embedded Chromium (JCEF), and LibVLC. It pairs TMDB catalog discovery with embedded web streaming, local video playback, and Internet Archive public-domain cinema.

## Features

- Native Windows desktop shell with animated startup preloader, custom title bar, window state persistence, and keyboard shortcuts (`Ctrl+F`, `Ctrl+1`–`5`, `Space`, `←`/`→`, `↑`/`↓`, `F`, `Esc`).
- **Home**: Rotating hero banner, Continue Watching with stored resume positions, Public Domain Cinema, Trending, Popular, Top Rated, Upcoming Releases (future-dated only), and Anime.
- **Discover**: Filterable catalog by category, genre, release year, minimum rating, language, and sort order with pagination.
- **Search**: Debounced multi-search across movies and TV shows with local search history.
- **Details**: Full-bleed backdrop, cast strip, seasons and episode browser, IMDb and streaming-server links, watchlist toggle, and local file launcher.
- **Embedded Web Player**: One-click “Watch Now” playback through 12 selectable streaming sources, powered by offline-bundled Chromium (JCEF). Supports TV episode navigation, source switching, a default source preference, fullscreen, and an external-browser fallback.
- **My Library**: Watchlist, Continue Watching, Viewing History, and Local Media folder scanner stored in `%LOCALAPPDATA%\Moviebox\data\moviebox.db`.
- **LibVLC Player**: Modular `PlaybackEngine` interface with hardware-backed `LibVlcPlaybackEngine`, seek, volume, playback speed, audio/subtitle track selection, and fullscreen cinema mode.
- **Themes & Updates**: Dark (`#07080A`), Light (`#F6F3EC`), and System Default themes plus GitHub Releases update checker.

## Architecture

```text
composeApp/        Desktop entry point, Koin DI, window shell, JCEF web player, MVI features
core/model/        Domain models, streaming providers, MVI contracts, Windows AppPaths
core/network/      Ktor client, TMDB API, Internet Archive API, GitHub Release API
core/database/     SQLite JDBC database, schema migrations, DAOs
core/playback/     PlaybackEngine interface and LibVlcPlaybackEngine (vlcj)
core/designsystem/ Theme tokens, glass surfaces, desktop cards
data/              Repository implementations and local media scanner
installer/windows/ NSIS script (Moviebox.nsi) producing Moviebox-Setup.exe
```

## Requirements

- Windows 10 or Windows 11 (64-bit)
- JDK 21 (for building from source; `Moviebox-Setup.exe` bundles its own runtime)
- VLC 64-bit (for LibVLC local/public-domain playback)
- NSIS 3.x (for building `Moviebox-Setup.exe`)

## Development Setup

Moviebox PC ships with a built-in TMDB API key, so catalog browsing works out of the box. You can override it with an environment variable or JVM property:

```powershell
$env:TMDB_API_KEY="your_tmdb_api_key"
.\gradlew.bat :composeApp:run
```

The embedded Chromium runtime (JCEF) is bundled in the app image and extracted on first use to `%LOCALAPPDATA%\Moviebox\jcef-bundle`. The first launch of an embedded source can take a few seconds while the runtime initializes.

## Building & Testing

Run all unit tests:

```powershell
.\gradlew.bat test --no-daemon
```

Create the bundled Windows application image:

```powershell
.\gradlew.bat :composeApp:createDistributable --no-daemon
```

Build the Windows installer (`dist\Moviebox-Setup.exe`):

```powershell
& "C:\Program Files (x86)\NSIS\makensis.exe" installer\windows\Moviebox.nsi
```

## Installation, Repair & Uninstall

- **Per-user install**: Installs to `%LOCALAPPDATA%\Programs\Moviebox\` without administrator privileges.
- **Repair / Upgrade**: Re-running `Moviebox-Setup.exe` detects an existing install and restores application files while preserving `%LOCALAPPDATA%\Moviebox\`.
- **Uninstall**: Removes application files and shortcuts, and asks before deleting local watchlist, history, and settings.

## Privacy & Attribution

- All watchlists, history, resume positions, and settings stay local in `%LOCALAPPDATA%\Moviebox\data\moviebox.db`. No analytics or telemetry are collected.
- Catalog metadata is provided by the [TMDB API](https://www.themoviedb.org/). Moviebox PC is not endorsed or certified by TMDB.
- Embedded streaming playback loads third-party public embed pages inside Chromium. Moviebox PC does not host or control those sources, and availability varies by region and title.
- Public-domain films are streamed from [Internet Archive](https://archive.org/) with explicit source attribution.
- Licensed under the [MIT License](LICENSE).
