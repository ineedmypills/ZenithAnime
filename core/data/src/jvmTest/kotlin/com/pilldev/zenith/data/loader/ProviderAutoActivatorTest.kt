package com.pilldev.zenith.data.loader

import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProviderAutoActivatorTest {
    private val settings = FakePlayerSettingsRepository()

    private fun createProvider(
        id: String,
        capabilities: Set<ProviderCapability>
    ): ZenithProvider =
        object : ZenithProvider {
            override val manifest = PluginManifest(
                id = ProviderId(id),
                name = id,
                version = "1.0",
                capabilities = capabilities,
            )

            override suspend fun dispose() {}
        }

    @Test
    fun activate_mediaSource_activatesStreamingSources() {
        val provider = createProvider("media_provider", setOf(ProviderCapability.MEDIA_SOURCE))
        ProviderAutoActivator.activate(provider, settings)

        assertTrue(settings.activeStreamingSources.value.contains("media_provider"))
        assertFalse(settings.activeTorrentSources.value.contains("media_provider"))
    }

    @Test
    fun activate_torrentSource_activatesTorrentSources() {
        val provider = createProvider("torrent_provider", setOf(ProviderCapability.TORRENT_SOURCE))
        ProviderAutoActivator.activate(provider, settings)

        assertTrue(settings.activeTorrentSources.value.contains("torrent_provider"))
        assertFalse(settings.activeStreamingSources.value.contains("torrent_provider"))
    }

    @Test
    fun activate_trackerCapability_doesNotActivateTorrentSources() {
        // ProviderCapability.TRACKER is for user list tracking (MAL/Shiki), NOT torrent trackers
        val provider = createProvider("catalog_tracker", setOf(ProviderCapability.TRACKER))
        ProviderAutoActivator.activate(provider, settings)

        assertFalse(settings.activeTorrentSources.value.contains("catalog_tracker"))
    }
}
