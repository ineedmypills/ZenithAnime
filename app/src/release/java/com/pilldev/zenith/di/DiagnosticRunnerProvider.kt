package com.pilldev.zenith.di

import android.content.Context
import com.pilldev.zenith.data.diagnostics.NoOpDiagnosticSuiteRunner
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DiagnosticSuiteRunner
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.usecase.player.ResolveEpisodeUrlUseCase
import io.ktor.client.HttpClient

public fun createDiagnosticSuiteRunner(
    client: HttpClient,
    playerSettings: PlayerSettingsRepository,
    appDispatchers: AppDispatchers,
    resolveEpisodeUrlUseCase: ResolveEpisodeUrlUseCase,
    context: Context,
    providerRegistry: ProviderRegistry,
): DiagnosticSuiteRunner = NoOpDiagnosticSuiteRunner()
