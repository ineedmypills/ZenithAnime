package com.pilldev.zenith.data.context

import com.pilldev.zenith.data.network.HostFilterPlugin
import com.pilldev.zenith.data.network.ProviderResilienceConfig
import com.pilldev.zenith.data.network.ProviderResiliencePlugin
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.StreamExtractorRegistry
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import io.ktor.client.HttpClient

public class DefaultProviderContext(
    private val providerId: ProviderId,
    rawHttpClient: HttpClient,
    private val settingsRepository: ProviderSettingsRepository,
    private val mirrorRepository: MirrorRepository? = null,
    private val streamExtractorRegistry: StreamExtractorRegistry? = null,
    allowedHosts: List<String> = emptyList(),
    resilienceConfig: (ProviderResilienceConfig.() -> Unit)? = null,
) : ProviderContext {
    override val httpClient: HttpClient =
        rawHttpClient.config {
            install(HostFilterPlugin) {
                this.providerId = this@DefaultProviderContext.providerId
                this.allowedHosts = allowedHosts
            }
            install(ProviderResiliencePlugin) {
                this.providerId = this@DefaultProviderContext.providerId
                resilienceConfig?.invoke(this)
            }
        }

    override fun getSetting(key: String): String? = settingsRepository.getSetting(providerId, key)

    override fun setSetting(
        key: String,
        value: String?,
    ) {
        settingsRepository.setSetting(providerId, key, value)
    }

    override suspend fun getEffectiveMirror(): String = mirrorRepository?.getEffectiveMirror(providerId.value).orEmpty()

    override suspend fun resolveStream(
        url: String,
        referer: String?,
    ): ProviderResult<List<ProviderMediaStream>> =
        streamExtractorRegistry?.extract(url, referer, this)
            ?: super.resolveStream(url, referer)
}
