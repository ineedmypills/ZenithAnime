package com.pilldev.zenith.data.torrent

import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTorrentSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TorrentSearcherTest {
    private class FakeTorrentTracker(
        override val name: String,
        private val results: List<TorrentResult> = emptyList(),
        private val shouldFail: Boolean = false,
    ) : TorrentTracker {
        override val manifest =
            PluginManifest(
                id = ProviderId(name.lowercase()),
                name = name,
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.TORRENT_SOURCE),
            )

        override suspend fun search(
            query: String,
            russianName: String?,
        ): List<TorrentResult> {
            if (shouldFail) throw IllegalStateException("Network error in $name")
            return results
        }

        override suspend fun dispose() {}
    }

    private class FakeSdkTorrentProvider(
        id: String,
        private val sources: List<ProviderTorrentSource>,
    ) : TorrentSourceProvider {
        override val manifest =
            PluginManifest(
                id = ProviderId(id),
                name = id,
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.TORRENT_SOURCE),
            )

        override suspend fun search(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderTorrentSource>> = ProviderResult.Success(sources)

        override suspend fun dispose() {}
    }

    @Test
    fun searchAll_queriesTrackersFromRegistryAndSortsByQualityAndSeeders() =
        runBlocking {
            val settings = FakePlayerSettingsRepository()
            settings._activeTorrentSources.value = setOf("TrackerB", "TrackerC")

            val trackerBResult =
                TorrentResult(
                    title = "Horimiya 720p",
                    magnetUri = "magnet:tracker_b",
                    quality = "720p",
                    seeders = 50,
                    trackerName = "TrackerB",
                )
            val trackerCResult =
                TorrentResult(
                    title = "Horimiya 1080p",
                    magnetUri = "magnet:tracker_c",
                    quality = "1080p",
                    seeders = 10,
                    trackerName = "TrackerC",
                )

            val registry =
                DefaultProviderRegistry(
                    initialProviders =
                        listOf(
                            FakeTorrentTracker("TrackerB", listOf(trackerBResult)),
                            FakeTorrentTracker("TrackerC", listOf(trackerCResult)),
                        ),
                )

            val searcher =
                TorrentSearcher(
                    settings = settings,
                    providerRegistry = registry,
                )

            val results = searcher.searchAll("Horimiya")
            assertEquals(2, results.size)
            // 1080p before 720p
            assertEquals("1080p", results[0].quality)
            assertEquals("TrackerC", results[0].trackerName)
            assertEquals("720p", results[1].quality)
            assertEquals("TrackerB", results[1].trackerName)
        }

    @Test
    fun searchAll_filtersDisabledTrackers() =
        runBlocking {
            val settings = FakePlayerSettingsRepository()
            settings._activeTorrentSources.value = setOf("TrackerB")

            val trackerBResult =
                TorrentResult(
                    title = "Horimiya 1080p",
                    magnetUri = "magnet:tracker_b",
                    quality = "1080p",
                    seeders = 20,
                    trackerName = "TrackerB",
                )
            val trackerCResult =
                TorrentResult(
                    title = "Horimiya 1080p",
                    magnetUri = "magnet:tracker_c",
                    quality = "1080p",
                    seeders = 100,
                    trackerName = "TrackerC",
                )

            val registry =
                DefaultProviderRegistry(
                    initialProviders =
                        listOf(
                            FakeTorrentTracker("TrackerB", listOf(trackerBResult)),
                            FakeTorrentTracker("TrackerC", listOf(trackerCResult)),
                        ),
                )

            val searcher =
                TorrentSearcher(
                    settings = settings,
                    providerRegistry = registry,
                )

            val results = searcher.searchAll("Horimiya")
            assertEquals(1, results.size)
            assertEquals("TrackerB", results[0].trackerName)
        }

    @Test
    fun searchAll_isolatedTrackerFailure_doesNotFailOtherTrackers() =
        runBlocking {
            val settings = FakePlayerSettingsRepository()
            settings._activeTorrentSources.value = setOf("TrackerB", "FailingTracker")

            val trackerBResult =
                TorrentResult(
                    title = "Horimiya 1080p",
                    magnetUri = "magnet:tracker_b",
                    quality = "1080p",
                    seeders = 20,
                    trackerName = "TrackerB",
                )

            val registry =
                DefaultProviderRegistry(
                    initialProviders =
                        listOf(
                            FakeTorrentTracker("TrackerB", listOf(trackerBResult)),
                            FakeTorrentTracker("FailingTracker", shouldFail = true),
                        ),
                )

            val searcher =
                TorrentSearcher(
                    settings = settings,
                    providerRegistry = registry,
                )

            val results = searcher.searchAll("Horimiya")
            assertEquals(1, results.size)
            assertEquals("TrackerB", results[0].trackerName)
        }

    @Test
    fun searchAll_supportsGenericSdkTorrentProviders() =
        runBlocking {
            val settings = FakePlayerSettingsRepository()
            settings._activeTorrentSources.value = setOf("custom-torrent")

            val sdkSource =
                ProviderTorrentSource(
                    title = "Bocchi The Rock 2160p",
                    magnetUri = "magnet:custom",
                    size = 1000L,
                    seeders = 42,
                    leechers = 5,
                    quality = "2160p",
                    trackerName = "custom-torrent",
                )

            val registry =
                DefaultProviderRegistry(
                    initialProviders =
                        listOf(
                            FakeSdkTorrentProvider("custom-torrent", listOf(sdkSource)),
                        ),
                )

            val searcher =
                TorrentSearcher(
                    settings = settings,
                    providerRegistry = registry,
                )

            val results = searcher.searchAll("Bocchi The Rock")
            assertEquals(1, results.size)
            assertEquals("2160p", results[0].quality)
            assertEquals("custom-torrent", results[0].trackerName)
            assertEquals(42, results[0].seeders)
        }
}
