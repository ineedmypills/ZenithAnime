package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.CatalogSearchResult
import com.pilldev.zenith.provider.CatalogSection
import com.pilldev.zenith.provider.ImportBatch
import com.pilldev.zenith.provider.ImportInstructionStep
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.TrackerProvider
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import com.pilldev.zenith.provider.model.UserMediaStatus

public class FakeCatalogProvider(
    id: String = "fake_catalog",
    name: String = "Fake Catalog",
) : BaseZenithProvider(),
    CatalogProvider {
    override val manifest: PluginManifest = PluginManifest(
        id = ProviderId(id),
        name = name,
        version = "1.0.0",
        capabilities = setOf(ProviderCapability.CATALOG),
    )

    public val searchResults: MutableList<CatalogMediaItem> = mutableListOf()
    public val detailsMap: MutableMap<String, CatalogMediaDetails> = mutableMapOf()
    public val homeSectionsList: MutableList<CatalogSection> = mutableListOf()
    public val relatedMap: MutableMap<String, List<CatalogMediaItem>> = mutableMapOf()

    override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Success(latencyMs = 1L, message = "Fake catalog active")

    override suspend fun search(
        query: String,
        page: Int,
        pageSize: Int,
        filters: Map<String, String>,
    ): ProviderResult<CatalogSearchResult> =
        ProviderResult.Success(
            CatalogSearchResult(items = searchResults.toList(), hasNextPage = false),
        )

    override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> {
        val details = detailsMap[mediaRef.id.value]
            ?: detailsMap[mediaRef.id.value.substringAfter(":")]
            ?: CatalogMediaDetails(
                mediaRef = mediaRef,
                title = "Fake Anime Title",
                description = "Fake description",
                posterUrl = "https://example.com/poster.jpg",
                episodesCount = 12,
            )
        return ProviderResult.Success(details)
    }

    override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = ProviderResult.Success(homeSectionsList.toList())

    override suspend fun getRelated(mediaRef: MediaRef): ProviderResult<List<CatalogMediaItem>> = ProviderResult.Success(relatedMap[mediaRef.id.value] ?: emptyList())
}

public class FakeTrackerProvider(
    id: String = "fake_tracker",
    name: String = "Fake Tracker",
) : BaseZenithProvider(),
    TrackerProvider {
    override val manifest: PluginManifest = PluginManifest(
        id = ProviderId(id),
        name = name,
        version = "1.0.0",
        capabilities = setOf(ProviderCapability.TRACKER),
    )

    public val watchedEpisodes: MutableMap<String, Int> = mutableMapOf()
    public val trackedStatuses: MutableMap<String, UserMediaStatus> = mutableMapOf()

    override suspend fun onEpisodeWatched(
        mediaRef: MediaRef,
        episode: Int
    ): ProviderResult<Unit> {
        watchedEpisodes[mediaRef.id.value] = episode
        return ProviderResult.Success(Unit)
    }

    override suspend fun syncStatus(
        mediaRef: MediaRef,
        status: UserMediaStatus
    ): ProviderResult<Unit> {
        trackedStatuses[mediaRef.id.value] = status
        return ProviderResult.Success(Unit)
    }
}

public class FakeImportProvider(
    id: String = "fake_import",
    name: String = "Fake Import",
    capabilities: Set<ProviderCapability> = setOf(ProviderCapability.IMPORT),
    override val supportedExtensions: List<String> = listOf("csv"),
    override val instructions: List<ImportInstructionStep> = listOf(
        ImportInstructionStep(stepNumber = 1, title = "Step 1", description = "Desc 1"),
        ImportInstructionStep(stepNumber = 2, title = "Step 2", description = "Desc 2"),
    ),
    public var batchResult: ProviderResult<ImportBatch> = ProviderResult.Success(
        ImportBatch(sourceName = name, entries = emptyList()),
    ),
) : BaseZenithProvider(),
    ImportProvider {
    override val manifest: PluginManifest = PluginManifest(
        id = ProviderId(id),
        name = name,
        version = "1.0.0",
        capabilities = capabilities,
    )

    override suspend fun parseBackup(data: ByteArray): ProviderResult<ImportBatch> = batchResult
}
