package com.pilldev.zenith.data.quickjs

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import com.pilldev.zenith.provider.ipc.ProviderWorkerResult
import com.pilldev.zenith.provider.ipc.ProviderWorkerValue
import com.pilldev.zenith.provider.model.PACKAGE_FORMAT
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderTestResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class QuickJsProviderIntegrationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val polymorphicKindJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        classDiscriminator = "kind"
    }

    @Test
    fun testGoldenManifestFormatV2() {
        val manifestStream = javaClass.getResourceAsStream("/quickjs/manifest_golden.json")
            ?: error("manifest_golden.json not found in test resources")
        val manifestContent = manifestStream.bufferedReader().use { it.readText() }
        val manifest = json.decodeFromString(PluginManifest.serializer(), manifestContent)

        assertEquals(ProviderId("sample-catalog"), manifest.id)
        assertEquals("Sample Catalog", manifest.name)
        assertEquals("1.0.0", manifest.version)
        assertEquals(PACKAGE_FORMAT, manifest.packageFormat)
        assertEquals("1.0.0", manifest.moduleApiVersion)
        assertEquals("index.js", manifest.entrypoint)
        assertTrue(manifest.capabilities.contains(ProviderCapability.CATALOG))
        assertTrue(manifest.capabilities.contains(ProviderCapability.TRACKER))
        assertEquals("Тестовый каталог", manifest.localizedNames["ru"])
    }

    @Test
    fun testProviderExecutionWithHostBrokerAndInBundleCheerio() =
        runTest {
            val dispatcher = Dispatchers.Default.limitedParallelism(1)
            val quickJs = QuickJs.create(dispatcher)

            try {
                // Enforce 64 MiB memory limit and 10s evaluation timeout
                quickJs.memoryLimit = 64L * 1024L * 1024L
                quickJs.evaluationTimeoutMillis = 10_000L

                // Load bundle containing @zenith/sdk/provider, @zenith/sdk/dom (Cheerio), and dispatcher
                val bundleStream = javaClass.getResourceAsStream("/quickjs/sample-provider.bundle.js")
                    ?: error("sample-provider.bundle.js not found in test resources")
                val bundleCode = bundleStream.bufferedReader().use { it.readText() }

                // Bind Host Broker fetch simulating Zenith Ktor client with host allowlist
                quickJs.asyncFunction("__zenith_host_fetch") { args ->
                    val requestJson = args.firstOrNull() as? String
                        ?: error("Missing requestJson in __zenith_host_fetch")
                    val req = json.parseToJsonElement(requestJson).jsonObject
                    val url = req["url"]?.jsonPrimitive?.content ?: ""

                    // Host allowlist check: only allow api.example.com
                    val host = url.substringAfter("://").substringBefore("/")
                    if (host != "api.example.com") {
                        """{"statusCode": 403, "body": "Forbidden by host allowlist"}"""
                    } else {
                        val syntheticHtml =
                            """
                            <div class="results">
                                <div class="item" data-id="101">
                                    <span class="title">Frieren: Beyond Journey's End</span>
                                </div>
                            </div>
                            """.trimIndent()
                        """{"statusCode": 200, "headers": {"content-type": "text/html"}, "body": ${Json.encodeToString(kotlinx.serialization.serializer(), syntheticHtml)}}"""
                    }
                }

                // Evaluate provider bundle
                quickJs.evaluate<Unit>(bundleCode)

                // 1. Test "Test" operation
                val testOp = """{"type": "Test"}"""
                val testResultRaw = dispatchOperation(quickJs, testOp)
                val testRes = json.parseToJsonElement(testResultRaw).jsonObject
                assertEquals("Success", testRes["type"]?.jsonPrimitive?.content)
                val testVal = testRes["value"]?.jsonObject
                assertEquals("Test", testVal?.get("type")?.jsonPrimitive?.content)
                val testInner = testVal?.get("result")?.jsonObject
                assertEquals(
                    true,
                    testInner
                        ?.get("success")
                        ?.jsonPrimitive
                        ?.content
                        ?.toBoolean()
                )
                assertEquals("QuickJS Pilot Provider is operational", testInner?.get("message")?.jsonPrimitive?.content)

                // Polymorphic deserialization check
                val parsedResult = polymorphicKindJson.decodeFromString(ProviderWorkerResult.serializer(), testResultRaw)
                val successResult = assertIs<ProviderWorkerResult.Success>(parsedResult)
                val testValue = assertIs<ProviderWorkerValue.Test>(successResult.value)
                val testResult = assertIs<ProviderTestResult.Success>(testValue.result)
                assertEquals("QuickJS Pilot Provider is operational", testResult.message)

                // 2. Test "CatalogSearch" operation: exercises host broker fetch + in-bundle Cheerio DOM parsing
                val searchOp = """{"type": "CatalogSearch", "query": "Frieren", "page": 1, "pageSize": 20}"""
                val searchResultRaw = dispatchOperation(quickJs, searchOp)
                val searchRes = json.parseToJsonElement(searchResultRaw).jsonObject

                assertEquals("Success", searchRes["type"]?.jsonPrimitive?.content)
                val searchVal = searchRes["value"]?.jsonObject
                assertEquals("CatalogSearch", searchVal?.get("type")?.jsonPrimitive?.content)

                val resultObj = searchVal?.get("result")?.jsonObject
                assertNotNull(resultObj)
                assertFalse(resultObj["hasNextPage"]?.jsonPrimitive?.content?.toBoolean() ?: true)

                val items = resultObj["items"]
                assertNotNull(items)
                assertTrue(items.toString().contains("Frieren: Beyond Journey's End"))
                assertTrue(items.toString().contains("101"))
                assertTrue(items.toString().contains("9.14"))

                // 3. Test "ResolveEpisode" operation
                val resolveOp = """{"type": "ResolveEpisode", "episode": {"url": "https://stream.example.com/frieren/ep1.m3u8"}}"""
                val resolveResultRaw = dispatchOperation(quickJs, resolveOp)
                val resolveRes = json.parseToJsonElement(resolveResultRaw).jsonObject
                assertEquals("Success", resolveRes["type"]?.jsonPrimitive?.content)
                val resolveStreams = resolveRes["value"]?.jsonObject?.get("result")?.toString() ?: ""
                assertTrue(resolveStreams.contains("https://stream.example.com/frieren/ep1.m3u8"))
                assertTrue(resolveStreams.contains("1080p"))

                // 4. Test "TorrentSearch" operation
                val torrentOp = """{"type": "TorrentSearch", "mediaRef": {"id": "101", "title": "Frieren"}}"""
                val torrentResultRaw = dispatchOperation(quickJs, torrentOp)
                val torrentRes = json.parseToJsonElement(torrentResultRaw).jsonObject
                assertEquals("Success", torrentRes["type"]?.jsonPrimitive?.content)
                val torrents = torrentRes["value"]?.jsonObject?.get("result")?.toString() ?: ""
                assertTrue(torrents.contains("Frieren [1080p Web-DL]"))
                assertTrue(torrents.contains("magnet:?xt=urn:btih:0123456789abcdef"))

                // 5. Test "SkipTimes" operation
                val skipOp = """{"type": "SkipTimes", "mediaRef": {"id": "101", "title": "Frieren"}, "episodeNumber": 1}"""
                val skipResultRaw = dispatchOperation(quickJs, skipOp)
                val skipRes = json.parseToJsonElement(skipResultRaw).jsonObject
                assertEquals("Success", skipRes["type"]?.jsonPrimitive?.content)
                val skipIntervals = skipRes["value"]?.jsonObject?.get("result")?.toString() ?: ""
                assertTrue(skipIntervals.contains("op"))
                assertTrue(skipIntervals.contains("90"))
                assertTrue(skipIntervals.contains("180"))

                // 6. Test graceful failure handling on unsupported or invalid operation
                val invalidOp = """{"type": "UnsupportedSpecialOp"}"""
                val invalidResultRaw = dispatchOperation(quickJs, invalidOp)
                val invalidRes = json.parseToJsonElement(invalidResultRaw).jsonObject
                assertEquals("Failed", invalidRes["type"]?.jsonPrimitive?.content)
                assertEquals("PROVIDER_FAILURE", invalidRes["code"]?.jsonPrimitive?.content)
                assertTrue(invalidRes["message"]?.jsonPrimitive?.content?.contains("Unsupported operation type") == true)

                // Verify QuickJS heap remained safely under the 64 MiB ceiling
                val memUsage = quickJs.memoryUsage
                assertTrue(memUsage.memoryUsedSize < 64L * 1024L * 1024L)
            } finally {
                quickJs.close()
                assertTrue(quickJs.isClosed)
            }
        }

    @Test
    fun testTemplateProviderBundleExecutionInQuickJs() =
        runTest {
            val candidatePaths = listOfNotNull(
                System.getenv("ZENITH_PROVIDER_TEMPLATE_BUNDLE")?.let { java.io.File(it) },
                System.getProperty("zenith.provider.template.bundle")?.let { java.io.File(it) },
                java.io.File("../zenith-provider-template/dist/index.js"),
                java.io.File("../../zenith-provider-template/dist/index.js"),
                java.io.File("../../../zenith-provider-template/dist/index.js"),
            )
            val templateBundlePath = candidatePaths.map { it.canonicalFile }.firstOrNull { it.exists() }
                ?: return@runTest

            val bundleCode = templateBundlePath.readText()
            val dispatcher = Dispatchers.Default.limitedParallelism(1)
            val quickJs = QuickJs.create(dispatcher)

            try {
                quickJs.memoryLimit = 64L * 1024L * 1024L
                quickJs.evaluationTimeoutMillis = 10_000L

                // Mock host broker fetch for template provider
                quickJs.asyncFunction("__zenith_host_fetch") { args ->
                    val requestJson = args.firstOrNull() as? String
                        ?: error("Missing requestJson in __zenith_host_fetch")
                    val req = json.parseToJsonElement(requestJson).jsonObject
                    val url = req["url"]?.jsonPrimitive?.content ?: ""

                    val syntheticHtml = if (url.contains("/search")) {
                        """
                        <div class="results">
                            <article class="anime-card" data-id="frieren-1" data-year="2023" data-score="9.14" data-episodes="28">
                                <h2 class="title">Frieren: Beyond Journey's End</h2>
                                <img class="poster" src="https://example.com/posters/frieren.jpg" alt="Poster" />
                            </article>
                        </div>
                        """.trimIndent()
                    } else if (url.contains("/anime/")) {
                        """
                        <div class="details">
                            <h1 class="title">Frieren: Beyond Journey's End</h1>
                            <p class="description">An elf and her companions journey towards Heaven.</p>
                            <img class="poster" src="https://example.com/posters/frieren.jpg" alt="Poster" />
                        </div>
                        """.trimIndent()
                    } else {
                        "OK"
                    }
                    """{"statusCode": 200, "headers": {"content-type": "text/html"}, "body": ${Json.encodeToString(kotlinx.serialization.serializer(), syntheticHtml)}}"""
                }

                // Evaluate template provider bundle
                quickJs.evaluate<Unit>(bundleCode)

                // 1. Test probe
                val testOp = """{"type": "Test"}"""
                val testResultRaw = dispatchOperation(quickJs, testOp)
                val testRes = json.parseToJsonElement(testResultRaw).jsonObject
                assertEquals("Success", testRes["type"]?.jsonPrimitive?.content)
                val testVal = testRes["value"]?.jsonObject?.get("result")?.jsonObject
                assertEquals(
                    true,
                    testVal
                        ?.get("success")
                        ?.jsonPrimitive
                        ?.content
                        ?.toBoolean()
                )
                assertEquals("Template Provider is operational", testVal?.get("message")?.jsonPrimitive?.content)

                // 2. ProbeStatus
                val statusOp = """{"type": "ProbeStatus"}"""
                val statusResultRaw = dispatchOperation(quickJs, statusOp)
                val statusRes = json.parseToJsonElement(statusResultRaw).jsonObject
                assertEquals("Success", statusRes["type"]?.jsonPrimitive?.content)
                val statusVal = statusRes["value"]?.jsonObject?.get("result")?.jsonObject
                assertEquals("OK", statusVal?.get("status")?.jsonPrimitive?.content)
                assertEquals(
                    true,
                    statusVal
                        ?.get("isOperational")
                        ?.jsonPrimitive
                        ?.content
                        ?.toBoolean()
                )

                // 3. ExecuteAction
                val actionOp = """{"type": "ExecuteAction", "actionId": "ping"}"""
                val actionResultRaw = dispatchOperation(quickJs, actionOp)
                val actionRes = json.parseToJsonElement(actionResultRaw).jsonObject
                assertEquals("Success", actionRes["type"]?.jsonPrimitive?.content)
                val actionVal = actionRes["value"]
                    ?.jsonObject
                    ?.get("result")
                    ?.jsonPrimitive
                    ?.content ?: ""
                assertTrue(actionVal.contains("Successfully reached mirror"))

                // 4. CatalogSearch probe
                val searchOp = """{"type": "CatalogSearch", "query": "Frieren", "page": 1, "pageSize": 20}"""
                val searchResultRaw = dispatchOperation(quickJs, searchOp)
                val searchRes = json.parseToJsonElement(searchResultRaw).jsonObject
                assertEquals("Success", searchRes["type"]?.jsonPrimitive?.content)
                val searchVal = searchRes["value"]?.jsonObject?.get("result")?.jsonObject
                val items = searchVal?.get("items")?.toString() ?: ""
                assertTrue(items.contains("Frieren: Beyond Journey's End"))
                assertTrue(items.contains("frieren-1"))

                // 5. CatalogDetails probe
                val detailsOp = """{"type": "CatalogDetails", "mediaRef": {"id": "frieren-1", "title": "Frieren"}}"""
                val detailsResultRaw = dispatchOperation(quickJs, detailsOp)
                val detailsRes = json.parseToJsonElement(detailsResultRaw).jsonObject
                assertEquals("Success", detailsRes["type"]?.jsonPrimitive?.content)
                val detailsVal = detailsRes["value"]?.jsonObject?.get("result")?.jsonObject
                assertEquals("Frieren: Beyond Journey's End", detailsVal?.get("title")?.jsonPrimitive?.content)
                assertEquals(
                    9.14,
                    detailsVal
                        ?.get("score")
                        ?.jsonPrimitive
                        ?.content
                        ?.toDouble()
                )

                // 6. MediaSources probe
                val sourcesOp = """{"type": "MediaSources", "mediaRef": {"id": "frieren-1", "title": "Frieren"}}"""
                val sourcesResultRaw = dispatchOperation(quickJs, sourcesOp)
                val sourcesRes = json.parseToJsonElement(sourcesResultRaw).jsonObject
                assertEquals("Success", sourcesRes["type"]?.jsonPrimitive?.content)
                val sourcesVal = sourcesRes["value"]?.jsonObject?.get("result")?.toString() ?: ""
                assertTrue(sourcesVal.contains("Original Dub"))

                // 7. ResolveEpisode probe
                val resolveOp = """{"type": "ResolveEpisode", "episode": {"number": 1, "url": "https://stream.example.com/frieren/ep1.m3u8"}}"""
                val resolveResultRaw = dispatchOperation(quickJs, resolveOp)
                val resolveRes = json.parseToJsonElement(resolveResultRaw).jsonObject
                assertEquals("Success", resolveRes["type"]?.jsonPrimitive?.content)
                val resolveVal = resolveRes["value"]?.jsonObject?.get("result")?.toString() ?: ""
                assertTrue(resolveVal.contains("https://stream.example.com/frieren/ep1.m3u8"))
                assertTrue(resolveVal.contains("1080p"))

                // 8. Unsupported operation error handling
                val invalidOp = """{"type": "UnsupportedTemplateOp"}"""
                val invalidResultRaw = dispatchOperation(quickJs, invalidOp)
                val invalidRes = json.parseToJsonElement(invalidResultRaw).jsonObject
                assertEquals("Failed", invalidRes["type"]?.jsonPrimitive?.content)
                assertEquals("PROVIDER_FAILURE", invalidRes["code"]?.jsonPrimitive?.content)

                // Verify QuickJS heap remains bounded under 64 MiB
                val memUsage = quickJs.memoryUsage
                assertTrue(memUsage.memoryUsedSize < 64L * 1024L * 1024L)
            } finally {
                quickJs.close()
                assertTrue(quickJs.isClosed)
            }
        }

    private suspend fun dispatchOperation(
        quickJs: QuickJs,
        opJson: String
    ): String {
        val deferred = CompletableDeferred<String>()
        quickJs.function("__zenith_on_result") { args ->
            deferred.complete(args.firstOrNull()?.toString() ?: "")
        }
        quickJs.function("__zenith_on_error") { args ->
            deferred.completeExceptionally(RuntimeException(args.firstOrNull()?.toString() ?: "Unknown error"))
        }

        val code =
            """
            __zenith_dispatch(${Json.encodeToString(kotlinx.serialization.serializer(), opJson)})
                .then(r => __zenith_on_result(r))
                .catch(e => __zenith_on_error(String(e)));
            """.trimIndent()

        quickJs.evaluate<Any?>(code)
        return deferred.await()
    }
}
