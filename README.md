# Moviebox PC (Java Desktop)

A 100% open-source, ad-free Windows desktop streaming client built with **Java 21**, an embedded local HTTP/persistence backend, and a dark cinema UI — featuring 12 switchable streaming servers, live TMDB discovery, TV season & episode navigation, and zero sign-in.

## Download

Download the standalone single-file Windows installer from the [Latest Release](https://github.com/arshhpersonal18/moviebox-pc/releases/latest):

- **`MovieboxInstaller.exe`** — Installs `Moviebox.exe` locally into `%LocalAppData%\Programs\Moviebox` with a bundled Java 21 runtime, Desktop & Start Menu shortcuts, and Windows Installed Apps registration (`Uninstall.bat`). No separate Java installation required.

## Features

- **Netflix-Style Dark Cinema UI** — `#07080A` ink, `#00D2FF` cyan accent, left navigation sidebar (`Home`, `Movies`, `Series`, `Watchlist`, `Settings`), rotating TMDB hero, and horizontal content rails.
- **12 Switchable Streaming Servers** — `VidLink HD`, `VidSrc.to`, `VidRift`, `EmbedWave`, `VidPrime`, `VidSrc.xyz`, `VidAPI`, `AutoEmbed`, `MultiEmbed`, `2Embed`, `MoviesAPI`, and `Nontongo`.
- **TV Season & Episode Drawer** — Browse seasons, pick episodes, and step Prev/Next without leaving the player.
- **System Tray & Native App Mode** — Embedded `HttpServer` on `127.0.0.1` with `/api/ping` lifecycle heartbeat and Windows System Tray menu (`Open Moviebox`, `Exit Moviebox`).
- **100% Local Privacy** — Zero accounts, zero telemetry. Watchlist and Continue Watching are saved locally in `%APPDATA%\MovieboxJava\store.json`.

## Build from Source

Requirements: **JDK 21** (with `javac`, `jar`, `jpackage`) and **.NET Framework 4.x** (`csc.exe`, built into Windows 10/11) for the installer.

```powershell
# 1. Compile Java & package Moviebox.exe app-image
javac --release 21 -d out src\com\arshhispro\moviebox\pc\MovieboxApp.java
Copy-Item resources\ui out\ui -Recurse -Force
jar --create --file input\moviebox-pc.jar --main-class com.arshhispro.moviebox.pc.MovieboxApp -C out .
jpackage --type app-image --name Moviebox --app-version 1.0.0 --icon resources\Moviebox.ico --input input --main-jar moviebox-pc.jar --main-class com.arshhispro.moviebox.pc.MovieboxApp --dest dist

# 2. Bundle installer (MovieboxInstaller.exe)
# Compress dist\Moviebox to installer\MovieboxPayload.zip and compile installer\MovieboxInstaller.cs with csc.exe
```

## Disclaimer

This product uses the TMDB API but is not endorsed or certified by TMDB. Moviebox does not host, upload, or store any media files.

## License

MIT License — see [LICENSE](./LICENSE). Built by **Arshit Gautam** ([@arshhispro](https://www.instagram.com/arshhispro/) · [arshit-gautam.de5.net](https://arshit-gautam.de5.net)).
