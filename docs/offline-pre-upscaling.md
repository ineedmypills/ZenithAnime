# Offline Video Pre-Upscaling & Export Architecture

This document defines the architecture for Roadmap Priority 1 (**Offline Video Pre-Upscaling & Export**): background pre-rendering of downloaded or cached episodes using ZenithAnime's bundled GLSL shaders (`Anime4K-Ultra`, `Anime4K`, `ArtCNN`, `RAVU`, `AMD CAS`) ahead of playback, with storage budget controls and user-accessible export.

The desktop transcoding design adapts the proven `ffmpeg` + `vf_libplacebo` + Vulkan pipeline pattern from [Th-Underscore/Anime4K-Batch](https://github.com/Th-Underscore/Anime4K-Batch), re-implemented natively in Kotlin without PowerShell or Windows batch wrappers.

---

## 1. Goals & Constraints

1. **Reuse bundled GLSL shaders**: Use the exact `.glsl` files resolved by `MpvShaderLibrary` and ordered by `VideoEnhancerPipelineBuilder` so offline output matches live `libmpv` playback.
2. **Zero script/shell wrapper dependencies**: Orchestrate processes directly from Kotlin (`ProcessBuilder` on Desktop, WorkManager + native pipeline on Android) with structured progress parsing and cancellation.
3. **Stream preservation**: Copy audio, subtitles, chapters, and font attachments without re-encoding (`-map 0 -c:a copy -c:s copy -c:t copy`) into MKV (default for subtitle fidelity) or MP4 (optional export target when subtitles are external or converted).
4. **Thermal, battery, and storage safety**: Enforce disk quota ceilings, pause/defer on battery or elevated thermal states (`ThermalMonitor`), and write atomically via `.part` temporary files.

---

## 2. Shared Domain & Queue Layer (`core:domain`, `core:data`)

### Job Model (`OfflineUpscaleJob`)
- `jobId: String`
- `episodeKey: String` (links to downloaded episode in Room)
- `sourcePath: String` (cached `.mp4` / `.mkv` / remuxed HLS stream)
- `outputPath: String` (pre-upscaled cache file or exported file)
- `engineRawId: String` and `presetMode: String` (e.g. `Anime4K-Ultra` + `Anime4K-Ultra DbL`)
- `targetScale: Float` or explicit `targetWidth`/`targetHeight` (e.g. `2.0f` or `3840x2160` cap)
- `container: UpscaleContainer` (`MKV`, `MP4`)
- `state: UpscaleJobState` (`QUEUED`, `PROBING`, `RUNNING`, `PAUSED_THERMAL`, `PAUSED_STORAGE`, `COMPLETED`, `FAILED`, `CANCELLED`)
- `progress: Float` (`0f..1f`), `fps: Float`, `etaSeconds: Long?`

### Storage Budget & Cache Policy
- Track total bytes of pre-upscaled artifacts separately from raw downloads.
- Before starting a job, estimate output size from duration and target bitrate/CRF and verify `availableBytes - estimatedBytes >= storageSafetyReserveBytes`.
- Support configurable auto-eviction (LRU or delete pre-upscaled file after episode is marked watched) and optional "Keep original" vs "Replace cached episode" mode.

---

## 3. Desktop Execution Backend (Linux, Windows, macOS)

### Primary Pipeline: FFmpeg + `vf_libplacebo` (Vulkan)
Adapted from `Anime4K-Batch`'s `glsl-transcode.ps1`:

1. **Probe input** (`ffprobe -v quiet -print_format json -show_format -show_streams`):
   - Extract resolution, pixel format (`pix_fmt`), color primaries, transfer characteristics (`color_trc`), color space, color range, duration, and stream layout.
   - Skip upscaling if source resolution already meets or exceeds the target resolution.
2. **Shader resolution**:
   - Build shader list via `VideoEnhancerPipelineBuilder.buildPipeline(...)`.
   - Resolve extracted `.glsl` paths via `MpvShaderLibrary.resolve(...)`.
   - Note: `Anime4K-Ultra` ships as a single self-contained `.glsl` file per preset (`Anime4K-Ultra_DbL.glsl`, etc.), which maps cleanly to a single `custom_shader_path` argument. Multi-shader chains concatenate into a temporary combined `.glsl` or sequential `libplacebo` stages.
3. **Filter graph**:
   ```text
   -init_hw_device vulkan
   -vf "format=<pix_fmt>,setparams=color_primaries=<prim>:color_trc=<trc>:colorspace=<space>:range=<range>,hwupload,setparams=color_primaries=<prim>:color_trc=<trc>:colorspace=<space>:range=<range>,libplacebo=format=yuv420p10le:upscaler=bilinear:w=<targetW>:h=<targetH>:custom_shader_path='<escapedShaderPath>':dithering=none:tonemapping=clip:colorspace=<space>:color_primaries=<prim>:color_trc=<trc>:range=<range>:disable_linear=1,hwdownload,format=yuv420p10le"
   ```
   - Preserves color metadata across `hwupload` / `hwdownload` to avoid BT.709/BT.601 color shifts.
   - Uses `yuv420p10le` output to prevent banding on anime gradients.
4. **Hardware Encoder Selection** (auto-probed once and cached):
   - NVIDIA: `hevc_nvenc` / `av1_nvenc` / `h264_nvenc`
   - AMD: `hevc_amf` / `h264_amf` (Windows), `hevc_vaapi` / `h264_vaapi` (Linux)
   - Intel: `hevc_qsv` / `hevc_vaapi`
   - macOS: `hevc_videotoolbox` / `h264_videotoolbox`
   - CPU fallback: `libx265` / `libx264` with capped thread count (`-threads`) so the UI stays responsive.
5. **Progress & Cancellation**:
   - Pass `-progress pipe:1 -nostats` to `ffmpeg` and parse `out_time_us` / `fps` / `speed` directly in a Kotlin coroutine.
   - Cancel cleanly by sending `q` to stdin, falling back to `destroyForcibly()` and deleting the `.part` file.

### Fallback Backend: `mpv` Encoding Mode
Because some Linux/macOS system `ffmpeg` packages are compiled without `--enable-libplacebo --enable-vulkan`, Desktop capability probing should check `ffmpeg -filters` for `libplacebo`. When absent, ZenithAnime can either:
- Prompt/use a bundled `ffmpeg` build with `libplacebo` + Vulkan enabled, or
- Fall back to `mpv` encoding mode (`--o=<out.mkv> --ovc=<codec> --glsl-shaders=<paths>`), which uses the same shader chain as live playback.

---

## 4. Android Execution Backend (Roadmap Priority 1 + 2)

Desktop `ffmpeg` + `libplacebo` binaries are not practical to bundle directly in Android APKs due to size and Vulkan/MediaCodec interop overhead. On Android, offline pre-upscaling runs inside a foreground `WorkManager` worker with two-phase implementation:

1. **Decode -> GPU Shader Pass -> Encode**:
   - `MediaExtractor` + `MediaCodec` hardware decoder outputting to an offscreen `Surface` / `ImageReader` (`AHardwareBuffer`).
   - Offscreen Vulkan (`libplacebo` or `libmpv` render context) applying the selected GLSL shader (`Anime4K-Ultra` fragment shaders work on both OpenGL ES and Vulkan without compute-shader restrictions).
   - `MediaCodec` hardware HEVC/AVC encoder (`createInputSurface()`) muxed with original audio/subtitle tracks via `MediaMuxer` (MP4) or libmkv/FFmpeg remuxer (MKV).
2. **Safeguards**:
   - Default constraints: `RequiresCharging = true` and `ThermalMonitor` status `< MODERATE`.
   - Pause automatically when the user starts active video playback so live decoding gets full GPU bandwidth.

---

## 5. Export Flow

- Pre-upscaled episodes are stored in the app's managed cache directory and transparently preferred by the player (bypassing live upscaling shaders when playing an already pre-upscaled file to save GPU/battery).
- **Export action**: Copies or moves the finished `.mkv`/`.mp4` to a user-chosen directory (`FileDialog` on Desktop, `ACTION_CREATE_DOCUMENT` / `MediaStore.Video` on Android) with consistent naming (`<Title> - S01E01 [Anime4K-Ultra].mkv`).
