package com.pilldev.zenith.data.loader

import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderCapability

internal object ProviderAutoActivator {
    fun activate(
        provider: ZenithProvider,
        settings: PlayerSettingsRepository?
    ) {
        if (settings == null) return
        val caps = provider.manifest.capabilities
        val id = provider.manifest.id.value
        if (caps.contains(ProviderCapability.CATALOG) && settings.metadataProvider.value.isBlank()) {
            settings.setMetadataProvider(id)
        }
        if (caps.contains(ProviderCapability.BALANCER) && settings.balancerProvider.value.isBlank()) {
            settings.setBalancerProvider(id)
        }
        if (caps.contains(ProviderCapability.MEDIA_SOURCE)) {
            settings.toggleStreamingSource(id, true)
        }
        if (caps.contains(ProviderCapability.TORRENT_SOURCE)) {
            settings.toggleTorrentSource(id, true)
        }
        if (caps.contains(ProviderCapability.SUBTITLES)) {
            settings.toggleSubtitleProvider(id, true)
        }
        if (caps.contains(ProviderCapability.POSTER_SOURCE)) {
            settings.togglePoster(id, true)
        }
        if (caps.contains(ProviderCapability.SKIP_TIMINGS)) {
            settings.toggleSkip(id, true)
        }
    }
}
