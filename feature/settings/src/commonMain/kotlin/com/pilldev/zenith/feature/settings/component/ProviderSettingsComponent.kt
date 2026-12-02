package com.pilldev.zenith.feature.settings.component

import com.arkivanov.decompose.ComponentContext
import com.pilldev.zenith.domain.model.MirrorEvaluation
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMirrorSpec
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import com.pilldev.zenith.ui.system.SystemStatusManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface ProviderSettingsComponent {
    public val providerId: String
    public val isDebug: Boolean
    public val provider: ZenithProvider?

    public suspend fun testProvider(): ProviderTestResult?

    public suspend fun executeAction(actionId: String): ProviderResult<String>?

    public fun observeSetting(
        key: String,
        defaultValue: String? = null
    ): Flow<String?>

    public fun setSetting(
        key: String,
        value: String?
    )

    public fun getMirrors(): List<ProviderMirrorSpec>

    public fun isAutoMirror(): Flow<Boolean>

    public fun getManualMirror(): Flow<String?>

    public fun setAutoMirror(auto: Boolean)

    public fun setManualMirror(url: String?)

    public fun observeMirrorEvaluations(): StateFlow<List<MirrorEvaluation>>

    public suspend fun probeMirrors(forceRefresh: Boolean)
}

public class DefaultProviderSettingsComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted override val providerId: String,
        private val providerSettingsRepository: ProviderSettingsRepository,
        private val mirrorRepository: MirrorRepository,
        private val providerRegistry: ProviderRegistry,
        private val systemStatusManager: SystemStatusManager
    ) : ProviderSettingsComponent,
        ComponentContext by componentContext {
        override val isDebug: Boolean get() = systemStatusManager.isDebug

        override val provider: ZenithProvider? get() = providerRegistry.getProvider(ProviderId(providerId))

        override suspend fun testProvider(): ProviderTestResult? = providerRegistry.testProvider(ProviderId(providerId))

        override suspend fun executeAction(actionId: String): ProviderResult<String>? = providerRegistry.executeProviderAction(ProviderId(providerId), actionId)

        override fun observeSetting(
            key: String,
            defaultValue: String?
        ): Flow<String?> = providerSettingsRepository.observeSetting(ProviderId(providerId), key, defaultValue)

        override fun setSetting(
            key: String,
            value: String?
        ) {
            providerSettingsRepository.setSetting(ProviderId(providerId), key, value)
        }

        override fun getMirrors(): List<ProviderMirrorSpec> = mirrorRepository.getAvailableMirrors(providerId)

        override fun isAutoMirror(): Flow<Boolean> = mirrorRepository.isAutoMirror(providerId)

        override fun getManualMirror(): Flow<String?> = mirrorRepository.getManualMirror(providerId)

        override fun setAutoMirror(auto: Boolean) {
            mirrorRepository.setAutoMirror(providerId, auto)
        }

        override fun setManualMirror(url: String?) {
            mirrorRepository.setManualMirror(providerId, url)
        }

        override fun observeMirrorEvaluations(): StateFlow<List<MirrorEvaluation>> = mirrorRepository.observeMirrorEvaluations(providerId)

        override suspend fun probeMirrors(forceRefresh: Boolean) {
            mirrorRepository.probeMirrors(providerId, forceRefresh)
        }
    }
