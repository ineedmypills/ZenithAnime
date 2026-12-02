package com.pilldev.zenith.data.subtitles

import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.SubtitleSourceProvider
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderSubtitle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CompositeSubtitleRepositoryTest {
    private val playerSettingsManager = FakePlayerSettingsRepository()

    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    private lateinit var fakeLiftProvider: FakeSubtitleProvider
    private lateinit var fakeSubProviderProvider: FakeSubtitleProvider
    private lateinit var providerRegistry: ProviderRegistry
    private lateinit var repository: CompositeSubtitleRepository

    private class FakeSubtitleProvider(
        name: String,
        private val subtitles: List<ProviderSubtitle> = emptyList(),
        var shouldFail: Boolean = false,
        private val downloadUrl: String? = null,
    ) : BaseZenithProvider(),
        SubtitleSourceProvider {
        override val manifest: PluginManifest =
            PluginManifest(
                id = ProviderId(name.lowercase()),
                name = name,
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.SUBTITLES),
            )

        override suspend fun searchSubtitles(
            query: String,
            languages: String,
            episodeNumber: Int?,
            seasonNumber: Int?,
        ): ProviderResult<List<ProviderSubtitle>> {
            if (shouldFail) return ProviderResult.Failure("Fake failure")
            return ProviderResult.Success(subtitles)
        }

        override suspend fun getDownloadLink(fileId: Long): ProviderResult<String?> {
            if (shouldFail) return ProviderResult.Failure("Fake failure")
            val matching = subtitles.firstOrNull { it.fileId == fileId }
            return if (matching != null) {
                ProviderResult.Success(matching.directUrl ?: downloadUrl ?: "https://example.com/dl/$fileId")
            } else if (fileId == 99999L && manifest.name == "SubProvider") {
                ProviderResult.Success(downloadUrl ?: "https://example.com/dl/$fileId.srt")
            } else {
                ProviderResult.Success(null)
            }
        }
    }

    @Before
    fun setup() {
        playerSettingsManager.setActiveSubtitleProviders(setOf("Lift", "SubProvider"))
        playerSettingsManager.setSubtitleFallbackOrder(listOf("Lift", "SubProvider"))

        val liftSub =
            ProviderSubtitle(
                fileId = 1001L,
                language = "ru",
                releaseName = "Lift: Русские",
                directUrl = "https://example.com/subs/horimiya_01.vtt",
                provider = "Lift",
            )
        val openSub =
            ProviderSubtitle(
                fileId = 99999L,
                language = "ru",
                releaseName = "SubProvider: Horimiya.Piece.E01",
                directUrl = "https://example.com/dl/99999.srt",
                provider = "SubProvider",
            )

        fakeLiftProvider = FakeSubtitleProvider("Lift", listOf(liftSub), downloadUrl = "https://example.com/subs/horimiya_01.vtt")
        fakeSubProviderProvider = FakeSubtitleProvider("SubProvider", listOf(openSub), downloadUrl = "https://example.com/dl/99999.srt")

        providerRegistry = DefaultProviderRegistry(listOf(fakeLiftProvider, fakeSubProviderProvider))

        repository =
            CompositeSubtitleRepository(
                providerRegistry = providerRegistry,
                playerSettingsManager = playerSettingsManager,
                appDispatchers = testDispatchers,
            )
    }

    @Test
    fun searchSubtitles_bothProvidersEnabled_ordersByFallbackOrder() =
        runBlocking {
            playerSettingsManager._activeSubtitleProviders.value = setOf("Lift", "SubProvider")
            playerSettingsManager._subtitleFallbackOrder.value = listOf("Lift", "SubProvider")

            val results = repository.searchSubtitles("Horimiya: Piece", "ru", 1, 1)

            assertEquals(2, results.size)
            assertEquals("Lift", results[0].provider)
            assertEquals("SubProvider", results[1].provider)
        }

    @Test
    fun searchSubtitles_reorderedFallback_ordersByReorderedFallback() =
        runBlocking {
            playerSettingsManager._activeSubtitleProviders.value = setOf("Lift", "SubProvider")
            playerSettingsManager._subtitleFallbackOrder.value = listOf("SubProvider", "Lift")

            val results = repository.searchSubtitles("Horimiya: Piece", "ru", 1, 1)

            assertEquals(2, results.size)
            assertEquals("SubProvider", results[0].provider)
            assertEquals("Lift", results[1].provider)
        }

    @Test
    fun searchSubtitles_oneProviderDisabled_returnsOnlyActive() =
        runBlocking {
            playerSettingsManager._activeSubtitleProviders.value = setOf("Lift")
            playerSettingsManager._subtitleFallbackOrder.value = listOf("Lift", "SubProvider")

            val results = repository.searchSubtitles("Horimiya: Piece", "ru", 1, 1)

            assertEquals(1, results.size)
            assertEquals("Lift", results[0].provider)
        }

    @Test
    fun searchSubtitles_providerFails_gracefullyReturnsRemaining() =
        runBlocking {
            playerSettingsManager._activeSubtitleProviders.value = setOf("Lift", "SubProvider")
            playerSettingsManager._subtitleFallbackOrder.value = listOf("Lift", "SubProvider")

            fakeLiftProvider.shouldFail = true

            val results = repository.searchSubtitles("Horimiya: Piece", "ru", 1, 1)

            assertEquals(1, results.size)
            assertEquals("SubProvider", results[0].provider)
        }

    @Test
    fun getDownloadLink_liftDirectLinkCached_returnsDirectUrl() =
        runBlocking {
            playerSettingsManager._activeSubtitleProviders.value = setOf("Lift")
            playerSettingsManager._subtitleFallbackOrder.value = listOf("Lift")

            val subs = repository.searchSubtitles("Horimiya: Piece", "ru", 1, 1)
            val sub = subs.first()

            val link = repository.getDownloadLink(sub.fileId)

            assertEquals("https://example.com/subs/horimiya_01.vtt", link)
        }

    @Test
    fun getDownloadLink_subProvider_requestsDownload() =
        runBlocking {
            val link = repository.getDownloadLink(99999L)

            assertEquals("https://example.com/dl/99999.srt", link)
        }
}
