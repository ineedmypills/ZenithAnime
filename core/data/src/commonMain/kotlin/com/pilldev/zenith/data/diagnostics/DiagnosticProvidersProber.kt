package com.pilldev.zenith.data.diagnostics

import com.pilldev.zenith.data.context.DefaultProviderContext
import com.pilldev.zenith.domain.model.DiagnosticCategory
import com.pilldev.zenith.domain.model.DiagnosticItemResult
import com.pilldev.zenith.domain.model.PlaybackStatus
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.model.ProviderTestResult
import io.ktor.client.HttpClient
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.TimeSource

public class DiagnosticProvidersProber(
    private val providerRegistry: ProviderRegistry,
    private val httpClient: HttpClient,
    private val settingsRepository: ProviderSettingsRepository,
) {
    public suspend fun probeAllProviders(output: MutableList<DiagnosticItemResult>) {
        val providers = providerRegistry.providers.value
        for (provider in providers) {
            val context = DefaultProviderContext(provider.manifest.id, httpClient, settingsRepository)
            val mark = TimeSource.Monotonic.markNow()
            val testResult =
                withTimeoutOrNull(5000L) {
                    runCatching { provider.test(context) }.getOrElse {
                        ProviderTestResult.Failure(it.message ?: "Unknown error")
                    }
                } ?: ProviderTestResult.Failure("Timeout (>5000ms)")

            val latency = mark.elapsedNow().inWholeMilliseconds
            val isSuccess = testResult is ProviderTestResult.Success
            val actualLatency =
                if (testResult is ProviderTestResult.Success && testResult.latencyMs > 0) {
                    testResult.latencyMs
                } else {
                    latency
                }

            output.add(
                DiagnosticItemResult(
                    id = "provider_${provider.manifest.id.value}",
                    name = "${provider.manifest.name} (v${provider.manifest.version})",
                    category = DiagnosticCategory.PROVIDERS,
                    playbackStatus = if (isSuccess) PlaybackStatus.PLAYING else PlaybackStatus.FAILED_HTTP_ERROR,
                    latencyMs = actualLatency,
                    endpointOrUrl = provider.manifest.homepage ?: provider.manifest.id.value,
                    details =
                        when (testResult) {
                            is ProviderTestResult.Success -> testResult.message
                            is ProviderTestResult.Failure -> testResult.error
                        },
                    errorExplanation = if (testResult is ProviderTestResult.Failure) testResult.message else null,
                ),
            )
        }
    }
}
