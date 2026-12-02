package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderVideoSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeSourceResolverTest {
    private val playerSettingsManager = FakePlayerSettingsRepository()

    @Test
    fun getEnabledMediaProviders_filtersByActiveSources() =
        runTest {
            playerSettingsManager._activeStreamingSources.value = setOf("custom_provider")

            val targetId = ProviderId("custom_provider")
            val fakeProvider =
                object : MediaSourceProvider {
                    override val manifest =
                        PluginManifest(
                            id = targetId,
                            name = "CustomProvider",
                            version = "1.0",
                            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
                        )

                    override suspend fun getSources(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderVideoSource>> = ProviderResult.Success(emptyList())

                    override suspend fun resolveStream(
                        episode: ProviderEpisode,
                    ): ProviderResult<List<ProviderMediaStream>> = ProviderResult.Success(emptyList())

                    override suspend fun dispose() {}
                }

            val registry = DefaultProviderRegistry(listOf(fakeProvider))
            val resolver = AnimeSourceResolver(playerSettingsManager, registry)

            val enabled = resolver.getEnabledMediaProviders()

            assertEquals(1, enabled.size)
            assertEquals(targetId, enabled[0].manifest.id)
        }

    @Test
    fun combineAndMapSources_mapsProviderIdAndFiltersEmpty() =
        runTest {
            val targetId = ProviderId("custom_provider")
            val fakeProvider =
                object : MediaSourceProvider {
                    override val manifest =
                        PluginManifest(
                            id = targetId,
                            name = "CustomProvider",
                            version = "1.0",
                            capabilities = setOf(ProviderCapability.MEDIA_SOURCE),
                        )

                    override suspend fun getSources(mediaRef: com.pilldev.zenith.provider.model.MediaRef): ProviderResult<List<ProviderVideoSource>> = ProviderResult.Success(emptyList())

                    override suspend fun resolveStream(
                        episode: ProviderEpisode,
                    ): ProviderResult<List<ProviderMediaStream>> = ProviderResult.Success(emptyList())

                    override suspend fun dispose() {}
                }

            val registry = DefaultProviderRegistry(listOf(fakeProvider))
            val resolver = AnimeSourceResolver(playerSettingsManager, registry)

            val sourceWithEp =
                ProviderVideoSource(
                    name = "CustomProvider",
                    translationName = "Crunchyroll",
                    episodes =
                        listOf(
                            ProviderEpisode(
                                number = 1,
                                url = "https://custom.stream/1",
                            ),
                        ),
                )
            val sourceEmpty =
                ProviderVideoSource(
                    name = "EmptyProvider",
                    translationName = "Empty",
                    episodes = emptyList(),
                )

            val results =
                listOf(
                    fakeProvider to ProviderResult.Success(listOf(sourceWithEp, sourceEmpty)),
                )

            val combined = resolver.combineAndMapSources(results, emptyList())

            assertEquals(1, combined.sources.size)
            assertEquals(targetId, combined.sources[0].providerId)
            assertEquals(targetId, combined.sources[0].episodes[0].providerId)
            assertFalse(combined.hasFailures)
        }

    @Test
    fun combineAndMapSources_withTorrentFailures_marksHasFailuresTrue() =
        runTest {
            val resolver = AnimeSourceResolver(playerSettingsManager, DefaultProviderRegistry(emptyList()))
            val combined = resolver.combineAndMapSources(emptyList(), emptyList(), hasTorrentFailures = true)

            assertTrue(combined.hasFailures)
            assertTrue(combined.sources.isEmpty())
        }
}
