# ZenithAnime

<p align="center">
  <a href="README.md"><b>English</b></a> | <a href="README.ru.md"><b>Русский</b></a>
</p>

<p align="center">
  <b>Cross-platform anime media player for Android, Android TV, and Desktop</b><br>
  <i>Kotlin Multiplatform | Compose Multiplatform | libmpv</i>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%20%7C%20Desktop-3DDC84?style=flat-square&logo=android" alt="Platform" />
  <img src="https://img.shields.io/badge/Engine-libmpv%20%2B%20mpv--android-darkblue?style=flat-square" alt="Engine" />
  <img src="https://img.shields.io/badge/UI-Compose%20Multiplatform%20%2B%20M3-blueviolet?style=flat-square" alt="UI" />
  <img src="https://img.shields.io/badge/Plugins-.zpk%20(QuickJS)-informational?style=flat-square" alt="Plugins" />
</p>

---

## Installation

- **Download Portal**: [zenith-anime.pages.dev](https://zenith-anime.pages.dev) — automatically detects your OS and Android ABI (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) and picks the recommended build.
- **GitHub Releases**: Prebuilt binaries for Android (`.apk` / `.aab`), Linux (`.deb` / `.rpm`), Windows (`.msi`), and macOS (`.dmg`) are published on the [Releases page](https://github.com/ineedmypills/ZenithAnime/releases).
- **Arch Linux (AUR)**: Install the prebuilt [`zenith-anime-bin`](https://aur.archlinux.org/packages/zenith-anime-bin) package with your preferred AUR helper (packaging files live in [`packaging/aur/zenith-anime-bin/`](packaging/aur/zenith-anime-bin/)):

```bash
yay -S zenith-anime-bin
# or
paru -S zenith-anime-bin
```

---

## Features & Roadmap

### Media Engine & Player
- [x] **MPV Video Engine**: Hardware-accelerated playback powered by `libmpv` (Desktop) and `mpv-android` (Android)
- [x] **Real-Time GPU Shaders**: ArtCNN (C4F32/C4F16), Anime4K (CNN/GAN), AMD FidelityFX CAS, RAVU Lite, and KrigBilateral (4:2:0 to 4:4:4)
- [x] **Post-Processing**: Debanding, 3D CGI anti-aliasing, and volume normalization
- [x] **Timecode Skip**: Opening and ending skip support via timecode plugins
- [x] **Stream Pre-Caching**: Background buffering of the next episode during playback
- [x] **Frame Interpolation (MEMC)**: MPV Temporal, MVTools Optical Flow, and AI RIFE via VapourSynth on Desktop
- [ ] **Offline Video Pre-Upscaling**: Background AI super-resolution for cached episodes ahead of playback to save battery and GPU load during watching

### Modular Provider Ecosystem (`.zpk` Plugins)
- [x] **Decoupled Core**: Application internals operate on neutral media references with no hardcoded site scrapers
- [x] **Provider Store**: One-click installation, batch updates, and custom repository management
- [x] **Configurable Catalog**: Switchable metadata catalogs via installed plugins
- [x] **Multi-Source Online Streaming**: Parallel voiceover and stream discovery across installed community plugins
- [x] **Torrent Streaming**: Sequential piece downloading and playback via embedded `jlibtorrent`
- [x] **External Subtitles**: Subtitle provider integration via plugins
- [x] **Fallback Chains**: Drag-and-drop priority ordering for poster and timecode providers
- [x] **In-Process QuickJS Sandbox**: TypeScript-to-JavaScript `.zpk` packages running in an isolated `QuickJS` runtime pool with 64 MiB heap limits, preemptive execution deadlines, and Ktor host allowlist filtering

### Downloads & Offline Cache
- [x] **Background Download Manager**: Queued episode and HLS/MP4 stream downloads for offline playback
- [x] **Torrent Session Persistence**: Fastresume piece map and torrent state restoration across restarts
- [x] **Storage Management**: Image and metadata cache controls with per-title and per-season cleanup
- [ ] **Offline Super-Resolution Export**: Exporting pre-upscaled episodes to device storage

### Bookmarks, History & Cloud Sync
- [x] **Local Bookmarks & Watch History**: AndroidX Room KMP database with SQLite FTS4 search, Paging 3, and per-episode progress tracking
- [x] **Bidirectional Cloud Sync**: Backup and sync via Google Drive's isolated `appDataFolder` (`zenith_backup.bundle.gz`)
- [x] **Backup Import Wizard**: Import backups from third-party apps via plugins with step-by-step export instructions and title matching
- [x] **Tracker Synchronization**: Two-way watch status synchronization with external trackers

### Design & Platforms
- [x] **Material 3 Expressive**: Spring-driven transitions, dynamic poster palettes (`MaterialKolor`), Android 12+ Monet wallpaper colors, and Haze 2.0 backdrop blur
- [x] **Multiplatform Codebase**: Shared `commonMain` UI, navigation (Decompose), state management (MVIKotlin), and DI (`kotlin-inject`) across Android and Desktop (Linux, Windows, macOS)
- [x] **Desktop Controls**: Command palette (`Ctrl+K` / `Ctrl+P`), keyboard shortcuts cheatsheet (`Ctrl+/` / `F1`), fullscreen (`F11`), and MPRIS/SMTC/Now Playing integration
- [x] **Clean Start Onboarding**: First-launch setup wizard without pre-installed providers
- [x] **Android TV & Leanback**: D-Pad focus rings, Android TV Home channels, MediaSession, and Picture-in-Picture

---

## Architecture

- `:app`: Android entrypoint, `MediaSession`, PiP, and Android TV integration
- `:desktopApp`: Desktop JVM entrypoint (Linux Wayland/X11, Windows, macOS), `libmpv` Skiko renderer, and semantics UI tests
- `:core:domain`: Pure Kotlin domain models, repository interfaces, and typed `Either<DomainError, T>` errors
- `:core:data`: AndroidX Room KMP database, DataStore preferences, Ktor clients, `QuickJS` runtime pool, `jlibtorrent`, and Google Drive sync
- `:core:di`: Compile-time dependency injection (`kotlin-inject` + KSP)
- `:core:ui`: Shared Compose Multiplatform UI, Material 3 tokens, GLSL shaders, and localization resources
- `:navigation`: Shared Decompose root/main navigation and deep-link routing
- `:feature:*`: `home`, `search`, `bookmarks`, `details`, `player`, `settings`, `onboarding`

Additional architecture specifications live in [`docs/`](docs/):
- [`docs/architecture.md`](docs/architecture.md)
- [`docs/testing.md`](docs/testing.md)
- [`docs/control-protocol.md`](docs/control-protocol.md)

---

## Build & Run

### Prerequisites
- JDK 21
- Android SDK (for `:app` builds)
- `libmpv` installed on the host system (for Desktop playback)

### Commands

```bash
# Build Android Debug APK
./gradlew :app:assembleDebug

# Run Desktop application
./gradlew :desktopApp:run

# Run unit tests
./gradlew test

# Run architectural and static checks
./gradlew check
```

## License

Licensed under the [MIT License](LICENSE).
