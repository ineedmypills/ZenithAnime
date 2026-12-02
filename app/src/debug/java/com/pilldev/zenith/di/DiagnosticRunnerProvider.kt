package com.pilldev.zenith.di

import android.content.Context
import com.pilldev.zenith.data.diagnostics.DefaultDiagnosticSuiteRunner
import com.pilldev.zenith.data.diagnostics.DiagnosticMetadataProber
import com.pilldev.zenith.data.diagnostics.DiagnosticPlayerProber
import com.pilldev.zenith.data.diagnostics.DiagnosticPostersProber
import com.pilldev.zenith.data.diagnostics.DiagnosticSourcesProber
import com.pilldev.zenith.data.diagnostics.DiagnosticSubtitlesProber
import com.pilldev.zenith.data.diagnostics.DiagnosticTimecodesProber
import com.pilldev.zenith.data.diagnostics.DiagnosticTorrentsProber
import com.pilldev.zenith.data.diagnostics.HeadlessMediaProbeEngine
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import io.ktor.client.HttpClient
import okio.Path.Companion.toPath

public fun createDiagnosticSuiteRunner(
    client: HttpClient,
    playerSettings: PlayerSettingsRepository,
    appDispatchers: AppDispatchers,
    resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    context: Context,
    providerRegistry: ProviderRegistry,
): DiagnosticSuiteRunner {
    val prober = HeadlessMediaProbeEngine(client)
    val metadataProber = DiagnosticMetadataProber(providerRegistry, playerSettings)
    val postersProber = DiagnosticPostersProber(client, providerRegistry, playerSettings)
    val timecodesProber = DiagnosticTimecodesProber(providerRegistry)
    val subtitlesProber = DiagnosticSubtitlesProber(null)
    val torrentsProber = DiagnosticTorrentsProber(playerSettings, null)
    val sourcesProber = DiagnosticSourcesProber(resolveEpisodeUrlUseCase, prober)
    val shaderLibrary =
        com.pilldev.zenith.feature.player.player.mpv.MpvShaderLibrary(
            targetDir = context.filesDir.absolutePath.toPath() / "shaders",
            sourceProvider = { fileName ->
                runCatching {
                    context.assets
                        .open("shaders/$fileName")
                        .bufferedReader()
                        .use { it.readText() }
                }.getOrNull()
            },
            isMobile = true,
        )
    val shaderProber =
        com.pilldev.zenith.feature.player.diagnostics.DefaultShaderDiagnosticsProber(
            shaderMapProvider = { shaderLibrary.getShaderMap() },
            appliedShaderProvider = { name, strength -> shaderLibrary.resolve(name, strength) },
            isMobilePlatform = true,
        )
    val playerProber = DiagnosticPlayerProber(playerSettings, shaderProber)

    return DefaultDiagnosticSuiteRunner(
        metadataProber = metadataProber,
        postersProber = postersProber,
        timecodesProber = timecodesProber,
        subtitlesProber = subtitlesProber,
        torrentsProber = torrentsProber,
        sourcesProber = sourcesProber,
        resolveEpisodeUrlUseCase = resolveEpisodeUrlUseCase,
        headlessMediaProbeEngine = prober,
        playerProber = playerProber,
        appDispatchers = appDispatchers,
    )
}
