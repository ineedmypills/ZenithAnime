# ZenithAnime Roadmap

This document tracks the current implementation status and planned work for ZenithAnime across Android, Android TV, and Desktop (Linux, Windows, macOS).

---

## Current Status (`v0.3.0`)

### Media Engine & Player
- [x] **MPV Core**: Hardware-accelerated playback via `libmpv` (`mpv-android` JNI on Android, `libmpv` JNA + Skiko OpenGL FBO / software buffer fallback on Desktop).
- [x] **Real-Time GPU Shaders**: 61 shared GLSL shaders including ArtCNN (C4F32/C4F16), Anime4K (CNN/GAN), Anime4K-Ultra (FSR + modified Anime4K), AMD FidelityFX CAS, RAVU Lite, and KrigBilateral (4:2:0 to 4:4:4).
- [x] **Post-Processing**: Debanding, 3D CGI anti-aliasing, and audio volume normalization.
- [x] **Frame Interpolation (MEMC)**: MPV Temporal, MVTools Optical Flow, and AI RIFE via VapourSynth on Desktop.
- [x] **Timecode Skip**: Opening and ending skip support via timecode plugins.
- [x] **System Media Controls**: Android `MediaSession`, `MediaStyle` notifications, AudioFocus, Picture-in-Picture, Linux MPRIS 2 (`dbus-java`), Windows SMTC, and macOS Now Playing.
- [ ] **Offline Video Pre-Upscaling**: Background pre-rendering of cached episodes with ArtCNN/Anime4K shaders ahead of playback to reduce runtime GPU load and battery drain.

### Modular Provider Ecosystem (`.zpk`)
- [x] **Decoupled Core**: Neutral media references with zero pre-installed repositories or hardcoded site scrapers.
- [x] **In-Process QuickJS Runtime Pool**: Isolated `QuickJS` execution with thread confinement (`limitedParallelism(1)`), 64 MiB heap ceilings, preemptive execution deadlines, idle disposal, and Ktor host allowlist mediation.
- [x] **Provider Store**: Repository management, one-click installation, batch updates, changelog previews, and content/NSFW filtering.
- [x] **Torrent Streaming**: Sequential piece downloading and fastresume persistence via `jlibtorrent` and an embedded Ktor local stream proxy.
- [x] **Fallback Chains**: Reorderable priority chains for posters, timecodes, and subtitles.

### Data, Downloads & Cloud Sync
- [x] **Room KMP & Full-Text Search**: AndroidX Room KMP 2.7+ with `BundledSQLiteDriver`, SQLite FTS4 search, and Paging 3 `RemoteMediator`.
- [x] **Typed Settings**: AndroidX DataStore Multiplatform backed by `kotlinx.serialization`.
- [x] **Offline Downloads**: Queued episode and HLS (RFC 8216) / MP4 downloads with per-title and per-season cache management.
- [x] **Google Drive Sync**: Bidirectional backup and sync via isolated `appDataFolder` (`zenith_backup.bundle.gz`) with conflict resolution.
- [x] **Backup Import**: Step-by-step import wizard for third-party backups with fuzzy title matching.
- [ ] **Offline Super-Resolution Export**: Exporting pre-upscaled episodes to device storage.

### UI & Platforms
- [x] **Unified Adaptive UI**: Single `commonMain` Compose Multiplatform UI adapting across Mobile, Tablet, Desktop, and Android TV.
- [x] **Material 3 Expressive**: Spring-driven layout transitions, dynamic poster palettes (`MaterialKolor`), Android 12+ Monet wallpaper theming, and Haze 2.0 backdrop blur.
- [x] **Desktop Shortcuts**: Command palette (`Ctrl+K` / `Ctrl+P`), shortcuts cheatsheet (`Ctrl+/` / `F1`), and fullscreen toggle (`F11`).
- [x] **Android TV & Leanback**: D-Pad focus rings, Android TV Home channels, and TV-friendly player controls.

---

## Upcoming Priorities

### 1. Offline Video Pre-Upscaling & Export
- Background worker pipeline for applying configured GLSL super-resolution shaders to downloaded/cached episodes (architecture spec: [docs/offline-pre-upscaling.md](docs/offline-pre-upscaling.md), adapted from `Anime4K-Batch`'s `ffmpeg` + `vf_libplacebo` + Vulkan pipeline on Desktop and offscreen GPU + `MediaCodec` on Android).
- Storage budget controls and export to user-accessible media directories.

### 2. Android Hardware Acceleration & AI Video
- Investigate Vulkan compute and NPU/GPU delegate paths for Android frame interpolation and pre-upscaling.
- Battery and thermal throttling safeguards for background video processing.

### 3. Build & Release Automation
- [x] Multi-platform GitHub Actions release pipeline for Android (split `.apk` + `.aab`) and Desktop (`.deb`, `.rpm`, `.msi`, `.dmg`), plus Arch Linux AUR packaging ([`packaging/aur/zenith-anime-bin/`](packaging/aur/zenith-anime-bin/)).
- [ ] Automated release signing and AUR publishing on tag push.
- [ ] Expanded end-to-end playback and provider integration test coverage in CI.
