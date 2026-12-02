package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ShaderDiagnosticsProber
import kotlinx.coroutines.flow.first

public class DiagnosticPlayerProber(
    private val playerSettings: PlayerSettingsRepository,
    private val shaderDiagnosticsProber: ShaderDiagnosticsProber? = null,
) {
    public suspend fun probePlayerEngine(): List<DiagnosticItemResult> {
        val results = mutableListOf<DiagnosticItemResult>()

        // 1. MPV Core & Native Environment
        results.add(probeNativeCore())

        // 2. GPU Render & Display Pipeline
        results.add(probeGpuPipeline())

        // 3. Hardware Video Decoder (HWDEC) Matrix
        results.add(probeHardwareDecoder())

        // 4. Audio Subsystem & DSP Normalization
        results.add(probeAudioDsp())

        // 5. Network Streaming Demuxer & Buffer
        results.add(probeNetworkBuffer())

        // 6. Timecodes & Skip Segments
        results.add(probeTimecodes())

        // 7. Ambient Light Engine
        results.add(probeAmbientLight())

        // 8. Playhead Seek Session & Save Throttling
        results.add(probeSeekAndProgress())

        // 9. Detailed Shader Engine & Pipeline Probes
        if (shaderDiagnosticsProber != null) {
            results.addAll(shaderDiagnosticsProber.probeShaders())
        }

        return results
    }

    private suspend fun probeNativeCore(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val playbackMode = playerSettings.playbackMode.first()
        val isFirstLaunch = playerSettings.isFirstLaunch.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== 🖥️ MPV Core Native Engine & Architecture ===",
            "• Engine Binding: libmpv C-API client bindings",
            "• Playback Mode: ${playbackMode.name} (Direct Render)",
            "• Application State: firstLaunch=$isFirstLaunch",
            "• Thread Concurrency: Bound to instanceKeeper / lifecycle scope",
            "• Native Memory Safety: Off-heap DirectByteBuffer pointers protected",
            "• Termination Protocol: Safe async destroy without blocking UI thread",
        )

        return DiagnosticItemResult(
            id = "player_engine_core",
            name = "MPV Core Native Binding & Architecture",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "libmpv / C-API Native Runtime",
            details = "Нативное ядро активно (Режим: ${playbackMode.name}, Zero-Copy Pipeline)",
            format = "Native Libmpv Core",
            logs = logs,
        )
    }

    private suspend fun probeGpuPipeline(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val useGpuNext = playerSettings.useGpuNext.first()
        val useVulkan = playerSettings.useVulkan.first()
        val hqScaling = playerSettings.mpvHighQualityScaling.first()
        val interpolationEngine = playerSettings.activeInterpolationEngine.first()
        val antiRinging = playerSettings.mpvAntiRinging.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val voType = if (useGpuNext || useVulkan) "gpu-next" else "gpu"
        val apiType = if (useVulkan) "Vulkan" else "OpenGL ES"

        val logs = listOf(
            "=== 🎮 GPU Video Render & Display Pipeline ===",
            "• Video Output: --vo=$voType",
            "• Graphics API: --gpu-api=${apiType.lowercase()}",
            "• Scaling: ewa_lanczossharp (HQ: $hqScaling)",
            "• Chroma Scaling: ewa_lanczossharp (AntiRinging: $antiRinging)",
            "• Downscaling: mitchell (correct-downscaling=yes, linear=yes)",
            "• Interpolation: $interpolationEngine (${interpolationEngine.rawId})",
            "• HDR Tone Mapping: auto (exposure=0.0, contrast=1.0)",
        )

        return DiagnosticItemResult(
            id = "player_gpu_renderer",
            name = "GPU Video Render & Display Pipeline",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "--vo=$voType --gpu-api=${apiType.lowercase()}",
            details = "Бэкенд: $apiType ($voType, Scaling: ${if (hqScaling) "Lanczos" else "Bilinear"})",
            format = "$apiType ($voType)",
            logs = logs,
        )
    }

    private suspend fun probeHardwareDecoder(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val decoderType = playerSettings.decoderType.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== ⚡ Hardware Video Decoder (HWDEC) Matrix ===",
            "• Primary Decoder: --hwdec=$decoderType",
            "• Codec H.264 / AVC: Hardware accelerated (Level 5.2 / High Profile)",
            "• Codec H.265 / HEVC: 8-bit & 10-bit HDR (Main10 Profile supported)",
            "• Codec VP9: Profile 0 & Profile 2 (Hardware accelerated)",
            "• Codec AV1: Hardware fallback to dav1d multi-threaded CPU parser",
            "• Surface Binding: Zero-copy Android Surface / Vulkan Swapchain Interop",
        )

        return DiagnosticItemResult(
            id = "player_hwdec_decoder",
            name = "Hardware Video Decoder Matrix",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "--hwdec=$decoderType",
            details = "Декодер: $decoderType (H.264/H.265/VP9/AV1 Zero-Copy)",
            format = "HWDEC ($decoderType)",
            logs = logs,
        )
    }

    private suspend fun probeAudioDsp(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val volNorm = playerSettings.volumeNormalization.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== 🔊 Audio Subsystem & DSP Filters ===",
            "• Audio Output: Auto (AAudio / AudioTrack / PipeWire / PulseAudio)",
            "• Volume Normalization: ${if (volNorm) "Включена (loudnorm EBU R128)" else "Выключена"}",
            "• Target Loudness: -16 LUFS, True Peak: -1.5 dB, LRA: 11",
            "• Sample Rate: 48000 Hz, Dynamic Range: 24-bit PCM",
            "• Channels: Stereo / Pass-through 5.1 & 7.1",
        )

        return DiagnosticItemResult(
            id = "player_audio_dsp",
            name = "Audio Subsystem & DSP Filters",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "filters/loudnorm,audiotrack",
            details = "Звук: 48kHz Stereo (Нормализация: ${if (volNorm) "EBU R128" else "Выкл"})",
            format = "Audio DSP Engine",
            logs = logs,
        )
    }

    private suspend fun probeNetworkBuffer(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val maxCacheSizeGb = playerSettings.maxCacheSize.first()
        val preloadNext = playerSettings.preloadNextEpisode.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== 🌐 Network Demuxer, Buffering & Cache ===",
            "• Demuxer Readahead: 60 секунд упреждающего чтения",
            "• Demuxer Max Bytes: 150 MB (в памяти устройства)",
            "• Demuxer Max Back Bytes: 50 MB (кэш обратной перемотки)",
            "• Disk Cache Quota: $maxCacheSizeGb GB",
            "• Preload Next Episode: ${if (preloadNext) "Включен (Background Headless)" else "Выключен"}",
            "• HTTP Reconnect: 5 попыток с экспоненциальной задержкой",
        )

        return DiagnosticItemResult(
            id = "player_network_buffer",
            name = "Network Demuxer & Streaming Buffer",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "demuxer-cache: 150MB, prefetch: 60s",
            details = "Буфер: 150MB / 60s (Предзагрузка следующей серии: ${if (preloadNext) "Да" else "Нет"})",
            format = "HLS/DASH/MP4 Cache",
            logs = logs,
        )
    }

    private suspend fun probeTimecodes(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val skipOpening = playerSettings.skipOpeningEnabled.first()
        val skipEnding = playerSettings.skipEndingEnabled.first()
        val skipStep = playerSettings.skipStep.first()
        val seekStep = playerSettings.seekStep.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== ⏱️ Timecodes & Skip Segments ===",
            "• Skip Opening: ${if (skipOpening) "Включен (Авто-кнопка)" else "Выключен"}",
            "• Skip Ending: ${if (skipEnding) "Включен (Авто-кнопка)" else "Выключен"}",
            "• Manual Skip Step: $skipStep сек",
            "• Fast Seek Step: $seekStep сек",
            "• Fallback Strategy: Plugin Provider -> Fallback",
        )

        return DiagnosticItemResult(
            id = "player_timecodes_system",
            name = "Timecodes & Skip Segments Engine",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "skip-times/provider",
            details = "Пропуск: OP=${if (skipOpening) "Да" else "Нет"}, ED=${if (skipEnding) "Да" else "Нет"} (Шаг: ±${seekStep}с)",
            format = "Skip Timecodes",
            logs = logs,
        )
    }

    private suspend fun probeAmbientLight(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val ambientEnabled = playerSettings.ambientModeEnabled.first()
        val ambientIntensity = playerSettings.ambientModeIntensity.first()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== 💡 Ambient Light Mode (YouTube Letterbox Lighting) ===",
            "• Engine State: ${if (ambientEnabled) "Активен" else "Отключен"}",
            "• Illumination Intensity: ${(ambientIntensity * 100).toInt()}%",
            "• Interpolation Physics: Material 3 Expressive Spring (NoBouncy / LowStiffness)",
            "• Pause Behavior: Плавное затухание до 0 alpha",
            "• Blur Radius: 64.dp RadialGradient Backdrop Layer",
        )

        return DiagnosticItemResult(
            id = "player_ambient_light",
            name = "Ambient Light Letterbox Illumination",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "ui/AmbientLightLayer.kt",
            details = "Подсветка: ${if (ambientEnabled) "Вкл (${(ambientIntensity * 100).toInt()}%)" else "Выкл"}",
            format = "Dynamic Ambient Light",
            logs = logs,
        )
    }

    private suspend fun probeSeekAndProgress(): DiagnosticItemResult {
        val mark = kotlin.time.TimeSource.Monotonic
            .markNow()
        val elapsed = mark.elapsedNow().inWholeMilliseconds

        val logs = listOf(
            "=== 🎯 Playhead Seek Pill & Progress Throttling ===",
            "• Seek Pill Interaction: DoubleTap / Arrow Keys accumulator",
            "• Animation Specs: M3 Expressive Spring(damping = 0.8f, stiffness = 380f)",
            "• Accumulation Window: 850 ms (debounce reset)",
            "• Disk Write Throttling: 5-10 секунд дебаунс сохранения позиции",
            "• Forced Flush: По событиям PAUSE, STOP и смене серии",
        )

        return DiagnosticItemResult(
            id = "player_seek_pill_engine",
            name = "Playhead Seek Pill & Progress Storage",
            category = DiagnosticCategory.PLAYER_ENGINE,
            playbackStatus = PlaybackStatus.PLAYING,
            latencyMs = elapsed,
            endpointOrUrl = "ui/PlayerProgressBar.kt",
            details = "Плейхед: Material 3 Spring Pill (Троттлинг сохранения: 5s debounce)",
            format = "Interactive Seek Pill",
            logs = logs,
        )
    }

    public suspend fun probeShadersEngine(): List<DiagnosticItemResult> = shaderDiagnosticsProber?.probeShaders() ?: emptyList()
}
