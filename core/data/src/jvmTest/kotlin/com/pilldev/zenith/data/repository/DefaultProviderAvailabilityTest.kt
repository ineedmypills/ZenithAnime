package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.model.ProviderAvailability
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultProviderAvailabilityTest {
    private class SimpleTestProvider(
        id: String,
        capabilities: Set<ProviderCapability>,
    ) : ZenithProvider {
        override val manifest = PluginManifest(
            id = ProviderId(id),
            name = id,
            version = "1.0",
            capabilities = capabilities,
        )

        override suspend fun dispose() = Unit
    }

    @Test
    fun emptyRegistryHasNoAvailability() {
        val registry = DefaultProviderRegistry()
        val avail = registry.availability.value

        assertEquals(ProviderAvailability.NONE, avail)
        assertFalse(registry.hasCatalogProvider())
        assertFalse(registry.hasVideoProvider())
        assertFalse(registry.hasSubtitleProvider())
        assertFalse(registry.hasSkipTimingsProvider())
    }

    @Test
    fun reactiveAvailabilityUpdatesOnRegisterAndUnregister() =
        runTest {
            val registry = DefaultProviderRegistry()

            val catalog = SimpleTestProvider("catalog", setOf(ProviderCapability.CATALOG))
            val video = SimpleTestProvider("video", setOf(ProviderCapability.MEDIA_SOURCE))
            val sub = SimpleTestProvider("subtitles", setOf(ProviderCapability.SUBTITLES))
            val skip = SimpleTestProvider("skip", setOf(ProviderCapability.SKIP_TIMINGS))

            registry.register(catalog)
            assertTrue(registry.hasCatalogProvider())
            assertTrue(registry.availability.value.hasCatalog)
            assertFalse(registry.hasVideoProvider())

            registry.register(video)
            assertTrue(registry.hasVideoProvider())
            assertTrue(registry.availability.value.hasVideo)

            registry.register(sub)
            assertTrue(registry.hasSubtitleProvider())
            assertTrue(registry.availability.value.hasSubtitles)

            registry.register(skip)
            assertTrue(registry.hasSkipTimingsProvider())
            assertTrue(registry.availability.value.hasSkipTimings)

            // Unregister video
            registry.unregister(video.manifest.id)
            assertFalse(registry.hasVideoProvider())
            assertFalse(registry.availability.value.hasVideo)
            assertTrue(registry.hasCatalogProvider())

            // Unregister catalog
            registry.unregister(catalog.manifest.id)
            assertFalse(registry.hasCatalogProvider())
            assertFalse(registry.availability.value.hasCatalog)

            // Unregister remaining
            registry.unregister(sub.manifest.id)
            registry.unregister(skip.manifest.id)
            assertFalse(registry.availability.value.hasAny)
        }
}
