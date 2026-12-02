package com.pilldev.zenith.desktop.control

import com.pilldev.zenith.data.repository.DefaultProviderRegistry
import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.CatalogMediaDetails
import com.pilldev.zenith.provider.CatalogMediaItem
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.CatalogSearchResult
import com.pilldev.zenith.provider.CatalogSection
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.PosterSourceProvider
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderEpisode
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import com.pilldev.zenith.provider.model.ProviderVideoSource
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ControlProviderResolverTest {
    private class MultiCapFakeProvider :
        BaseZenithProvider(),
        CatalogProvider,
        MediaSourceProvider,
        PosterSourceProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("multi_provider"),
            name = "Multi Provider",
            version = "1.0.0",
            capabilities = setOf(
                ProviderCapability.CATALOG,
                ProviderCapability.MEDIA_SOURCE,
                ProviderCapability.POSTER_SOURCE,
            ),
        )

        override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Success(latencyMs = 1L, message = "Multi provider ready")

        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
            filters: Map<String, String>,
        ): ProviderResult<CatalogSearchResult> =
            ProviderResult.Success(
                CatalogSearchResult(
                    items = listOf(CatalogMediaItem(MediaRef(MediaId("1"), title = "Horimiya"), title = "Horimiya")),
                    hasNextPage = false,
                ),
            )

        override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> = ProviderResult.Success(CatalogMediaDetails(mediaRef, title = "Horimiya"))

        override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = ProviderResult.Success(emptyList())

        override suspend fun getSources(mediaRef: MediaRef): ProviderResult<List<ProviderVideoSource>> =
            ProviderResult.Success(
                listOf(
                    ProviderVideoSource(
                        name = "Source 1",
                        episodes = listOf(ProviderEpisode(number = 1, url = "https://example.com/1.m3u8")),
                    ),
                ),
            )

        override suspend fun getPoster(mediaRef: MediaRef): ProviderResult<String?> = ProviderResult.Success("https://example.com/poster.jpg")
    }

    private class SingleCapFakeProvider :
        BaseZenithProvider(),
        CatalogProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("single_catalog"),
            name = "Single Catalog",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.CATALOG),
        )

        override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Success(latencyMs = 1L, message = "Catalog ready")

        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
            filters: Map<String, String>,
        ): ProviderResult<CatalogSearchResult> =
            ProviderResult.Success(
                CatalogSearchResult(items = emptyList(), hasNextPage = false),
            )

        override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> = ProviderResult.Success(CatalogMediaDetails(mediaRef, title = "Test"))

        override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = ProviderResult.Success(emptyList())
    }

    @Test
    fun testMultiCapabilityProviderResolvesAllCapabilitiesWhenUnspecified() =
        runTest {
            val multiProvider = MultiCapFakeProvider()
            val registry = DefaultProviderRegistry(initialProviders = listOf(multiProvider))
            val resolver = ControlProviderResolver(registry)

            val params = buildJsonObject {
                put("providerId", JsonPrimitive("multi_provider"))
                put("title", JsonPrimitive("Horimiya"))
            }

            val result = resolver.resolve(params)
            assertEquals("multi_provider", result["providerId"]?.jsonPrimitive?.content)
            assertEquals("MULTI", result["type"]?.jsonPrimitive?.content)
            assertEquals("success", result["status"]?.jsonPrimitive?.content)

            val capabilitiesArray = result["capabilities"]?.jsonArray
            assertNotNull(capabilitiesArray)
            assertEquals(3, capabilitiesArray.size)

            val resultsObj = result["results"]?.jsonObject
            assertNotNull(resultsObj)
            assertEquals(
                "success",
                resultsObj["CATALOG"]
                    ?.jsonObject
                    ?.get("status")
                    ?.jsonPrimitive
                    ?.content
            )
            assertEquals(
                "success",
                resultsObj["MEDIA_SOURCE"]
                    ?.jsonObject
                    ?.get("status")
                    ?.jsonPrimitive
                    ?.content
            )
            assertEquals(
                "success",
                resultsObj["POSTER_SOURCE"]
                    ?.jsonObject
                    ?.get("status")
                    ?.jsonPrimitive
                    ?.content
            )
        }

    @Test
    fun testMultiCapabilityProviderResolvesSingleCapabilityWhenExplicitlySpecified() =
        runTest {
            val multiProvider = MultiCapFakeProvider()
            val registry = DefaultProviderRegistry(initialProviders = listOf(multiProvider))
            val resolver = ControlProviderResolver(registry)

            val params = buildJsonObject {
                put("providerId", JsonPrimitive("multi_provider"))
                put("capability", JsonPrimitive("MEDIA_SOURCE"))
                put("title", JsonPrimitive("Horimiya"))
            }

            val result = resolver.resolve(params)
            assertEquals("multi_provider", result["providerId"]?.jsonPrimitive?.content)
            assertEquals("MEDIA_SOURCE", result["type"]?.jsonPrimitive?.content)
            assertEquals("success", result["status"]?.jsonPrimitive?.content)
            assertEquals("1", result["sourcesCount"]?.jsonPrimitive?.content)
        }

    @Test
    fun testUnsupportedCapabilityReturnsFailure() =
        runTest {
            val multiProvider = MultiCapFakeProvider()
            val registry = DefaultProviderRegistry(initialProviders = listOf(multiProvider))
            val resolver = ControlProviderResolver(registry)

            val params = buildJsonObject {
                put("providerId", JsonPrimitive("multi_provider"))
                put("capability", JsonPrimitive("TORRENT_SOURCE"))
                put("title", JsonPrimitive("Horimiya"))
            }

            val result = resolver.resolve(params)
            assertEquals("multi_provider", result["providerId"]?.jsonPrimitive?.content)
            assertEquals("failure", result["status"]?.jsonPrimitive?.content)
            assertNotNull(result["error"])
        }

    @Test
    fun testSingleCapabilityProviderReturnsSingleResultDirectly() =
        runTest {
            val singleProvider = SingleCapFakeProvider()
            val registry = DefaultProviderRegistry(initialProviders = listOf(singleProvider))
            val resolver = ControlProviderResolver(registry)

            val params = buildJsonObject {
                put("providerId", JsonPrimitive("single_catalog"))
                put("title", JsonPrimitive("Horimiya"))
            }

            val result = resolver.resolve(params)
            assertEquals("single_catalog", result["providerId"]?.jsonPrimitive?.content)
            assertEquals("CATALOG", result["type"]?.jsonPrimitive?.content)
            assertEquals("success", result["status"]?.jsonPrimitive?.content)
        }

    private class ThrowingFakeProvider :
        BaseZenithProvider(),
        CatalogProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("throwing_provider"),
            name = "Throwing Provider",
            version = "1.0.0",
            capabilities = setOf(ProviderCapability.CATALOG),
        )

        override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Failure("Boom")

        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
            filters: Map<String, String>,
        ): ProviderResult<CatalogSearchResult> = error("Explosive catalog crash")

        override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> = error("Explosive catalog crash")

        override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = error("Explosive catalog crash")
    }

    private class InferredCapProvider :
        BaseZenithProvider(),
        CatalogProvider {
        override val manifest: PluginManifest = PluginManifest(
            id = ProviderId("inferred_catalog"),
            name = "Inferred Catalog",
            version = "1.0.0",
            capabilities = emptySet(),
        )

        override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Success(message = "OK", latencyMs = 1L)

        override suspend fun search(
            query: String,
            page: Int,
            pageSize: Int,
            filters: Map<String, String>,
        ): ProviderResult<CatalogSearchResult> = ProviderResult.Success(CatalogSearchResult(emptyList(), false))

        override suspend fun getDetails(mediaRef: MediaRef): ProviderResult<CatalogMediaDetails> = ProviderResult.Success(CatalogMediaDetails(mediaRef, "Title"))

        override suspend fun getHomeSections(): ProviderResult<List<CatalogSection>> = ProviderResult.Success(emptyList())
    }

    @Test
    fun testCapabilityThrowsExceptionReturnsFailure() =
        runTest {
            val throwingProvider = ThrowingFakeProvider()
            val registry = DefaultProviderRegistry(initialProviders = listOf(throwingProvider))
            val resolver = ControlProviderResolver(registry)

            val params = buildJsonObject {
                put("providerId", JsonPrimitive("throwing_provider"))
            }

            val result = resolver.resolve(params)
            assertEquals("throwing_provider", result["providerId"]?.jsonPrimitive?.content)
            assertEquals("CATALOG", result["type"]?.jsonPrimitive?.content)
            assertEquals("failure", result["status"]?.jsonPrimitive?.content)
            assertEquals("Explosive catalog crash", result["error"]?.jsonPrimitive?.content)
        }

    @Test
    fun testInferredCapabilityResolvesWhenManifestCapabilitiesEmpty() =
        runTest {
            val inferredProvider = InferredCapProvider()
            val registry = DefaultProviderRegistry(initialProviders = listOf(inferredProvider))
            val resolver = ControlProviderResolver(registry)

            val params = buildJsonObject {
                put("providerId", JsonPrimitive("inferred_catalog"))
                put("capability", JsonPrimitive("CATALOG"))
            }

            val result = resolver.resolve(params)
            assertEquals("inferred_catalog", result["providerId"]?.jsonPrimitive?.content)
            assertEquals("CATALOG", result["type"]?.jsonPrimitive?.content)
            assertEquals("success", result["status"]?.jsonPrimitive?.content)
        }
}
