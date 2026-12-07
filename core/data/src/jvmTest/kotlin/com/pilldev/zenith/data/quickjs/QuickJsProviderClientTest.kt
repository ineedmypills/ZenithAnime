package com.pilldev.zenith.data.quickjs

import com.pilldev.zenith.data.loader.DefaultProviderWorkerBroker
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.ipc.ProviderWorkerOperation
import com.pilldev.zenith.provider.ipc.ProviderWorkerResult
import com.pilldev.zenith.provider.ipc.ProviderWorkerValue
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderLocaleBundle
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class QuickJsProviderClientTest {
    private object TestAppDispatchers : AppDispatchers {
        override val main = Dispatchers.Unconfined
        override val io = Dispatchers.Default
        override val default = Dispatchers.Default
        override val unconfined = Dispatchers.Unconfined
    }

    private lateinit var pool: DefaultQuickJsRuntimePool

    @BeforeTest
    fun setUp() {
        pool = DefaultQuickJsRuntimePool(
            appDispatchers = TestAppDispatchers,
            config = QuickJsPoolConfig(idleTimeoutMillis = 60_000L),
        )
    }

    @AfterTest
    fun tearDown() {
        pool.close()
    }

    private class InMemorySettings : ProviderSettingsRepository {
        private val values = mutableMapOf<Pair<ProviderId, String>, String>()

        override fun getSetting(
            providerId: ProviderId,
            key: String,
            defaultValue: String?,
        ): String? = values[providerId to key] ?: defaultValue

        override fun setSetting(
            providerId: ProviderId,
            key: String,
            value: String?,
        ) {
            if (value == null) {
                values.remove(providerId to key)
            } else {
                values[providerId to key] = value
            }
        }

        override fun observeSetting(
            providerId: ProviderId,
            key: String,
            defaultValue: String?,
        ): Flow<String?> = kotlinx.coroutines.flow.flowOf(getSetting(providerId, key, defaultValue))
    }

    private fun createClient(
        manifest: PluginManifest,
        jsCode: String,
        defaultLocale: String = "en",
    ): QuickJsProviderClient {
        val broker = DefaultProviderWorkerBroker(
            manifest = manifest,
            engine = MockEngine { respondOk() },
            settingsRepository = InMemorySettings(),
        )
        return QuickJsProviderClient(
            manifest = manifest,
            jsCode = jsCode,
            pool = pool,
            broker = broker,
            defaultLocale = defaultLocale,
        )
    }

    @Test
    fun testHostLocaleAndTranslation_defaultsAndDynamicallySwitches() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-i18n"),
                name = "Test Provider",
                version = "1.0.0",
                i18n = mapOf(
                    "ru" to ProviderLocaleBundle(
                        strings = mapOf("greeting" to "Привет мир!"),
                    ),
                    "en" to ProviderLocaleBundle(
                        strings = mapOf("greeting" to "Hello World!"),
                    ),
                ),
            )

            val jsCode =
                """
                globalThis.__zenith_dispatch = async function(opJson) {
                    const op = JSON.parse(opJson);
                    const locale = globalThis.__zenith_host_locale();
                    const greeting = globalThis.__zenith_host_t("greeting");
                    const fallback = globalThis.__zenith_host_t("missing_key", "Fallback Value");
                    return JSON.stringify({
                        kind: "Success",
                        value: {
                            kind: "ActionResult",
                            result: JSON.stringify({ locale, greeting, fallback })
                        }
                    });
                };
                """.trimIndent()

            val clientRu = createClient(manifest, jsCode, defaultLocale = "ru")
            val resRu = clientRu.invoke(ProviderWorkerOperation.ExecuteAction("probe"))
            assertIs<ProviderWorkerResult.Success>(resRu)
            val valueRu = assertIs<ProviderWorkerValue.ActionResult>(resRu.value)
            assertTrue(valueRu.result.contains("\"locale\":\"ru\""))
            assertTrue(valueRu.result.contains("\"greeting\":\"Привет мир!\""))
            assertTrue(valueRu.result.contains("\"fallback\":\"Fallback Value\""))

            clientRu.dispose()

            val clientEn = createClient(manifest, jsCode, defaultLocale = "en")
            val resEn = clientEn.invoke(ProviderWorkerOperation.ExecuteAction("probe"))
            assertIs<ProviderWorkerResult.Success>(resEn)
            val valueEn = assertIs<ProviderWorkerValue.ActionResult>(resEn.value)
            assertTrue(valueEn.result.contains("\"locale\":\"en\""))
            assertTrue(valueEn.result.contains("\"greeting\":\"Hello World!\""))

            clientEn.dispose()
        }

    @Test
    fun testIsolatedStorage_threadSafetyAndOperations() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-storage"),
                name = "Storage Provider",
                version = "1.0.0",
            )

            val jsCode =
                """
                globalThis.__zenith_dispatch = async function(opJson) {
                    const op = JSON.parse(opJson);
                    if (op.actionId === "set") {
                        await globalThis.__zenith_host_storage_set("csrf", "secret123");
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "ok" } });
                    }
                    if (op.actionId === "get") {
                        const token = await globalThis.__zenith_host_storage_get("csrf");
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: String(token) } });
                    }
                    if (op.actionId === "del") {
                        await globalThis.__zenith_host_storage_del("csrf");
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "deleted" } });
                    }
                    return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "unknown" } });
                };
                """.trimIndent()

            val client = createClient(manifest, jsCode)
            client.invoke(ProviderWorkerOperation.ExecuteAction("set"))
            val getRes = client.invoke(ProviderWorkerOperation.ExecuteAction("get"))
            assertIs<ProviderWorkerResult.Success>(getRes)
            val valGet = assertIs<ProviderWorkerValue.ActionResult>(getRes.value)
            assertEquals("secret123", valGet.result)

            client.invoke(ProviderWorkerOperation.ExecuteAction("del"))
            val getAfterDel = client.invoke(ProviderWorkerOperation.ExecuteAction("get"))
            assertIs<ProviderWorkerResult.Success>(getAfterDel)
            val valAfterDel = assertIs<ProviderWorkerValue.ActionResult>(getAfterDel.value)
            assertEquals("null", valAfterDel.result)

            client.dispose()
        }

    @Test
    fun testIsolatedCache_ttlExpiry() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-cache"),
                name = "Cache Provider",
                version = "1.0.0",
            )

            val jsCode =
                """
                globalThis.__zenith_dispatch = async function(opJson) {
                    const op = JSON.parse(opJson);
                    if (op.actionId === "set_short_ttl") {
                        // 1 ms TTL (should expire almost immediately)
                        await globalThis.__zenith_host_cache_set("temp", "cached_val", 1);
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "set" } });
                    }
                    if (op.actionId === "set_long_ttl") {
                        // 1 hour TTL
                        await globalThis.__zenith_host_cache_set("stable", "long_val", 3600000);
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "set" } });
                    }
                    if (op.actionId === "get_stable") {
                        const v = await globalThis.__zenith_host_cache_get("stable");
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: String(v) } });
                    }
                    if (op.actionId === "get_temp") {
                        const v = await globalThis.__zenith_host_cache_get("temp");
                        return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: String(v) } });
                    }
                    return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "unknown" } });
                };
                """.trimIndent()

            val client = createClient(manifest, jsCode)
            client.invoke(ProviderWorkerOperation.ExecuteAction("set_short_ttl"))
            client.invoke(ProviderWorkerOperation.ExecuteAction("set_long_ttl"))

            // Stable item should be present
            val resStable = client.invoke(ProviderWorkerOperation.ExecuteAction("get_stable"))
            assertIs<ProviderWorkerResult.Success>(resStable)
            assertEquals("long_val", (resStable.value as ProviderWorkerValue.ActionResult).result)

            // Wait a small delay to ensure 1 ms TTL expires
            kotlinx.coroutines.delay(10)

            // Temp item should have expired
            val resTemp = client.invoke(ProviderWorkerOperation.ExecuteAction("get_temp"))
            assertIs<ProviderWorkerResult.Success>(resTemp)
            assertEquals("null", (resTemp.value as ProviderWorkerValue.ActionResult).result)

            client.dispose()
        }

    @Test
    fun testConcurrentStorageAccess_doesNotThrowConcurrentModification() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-concurrency"),
                name = "Concurrency Provider",
                version = "1.0.0",
            )

            val jsCode =
                """
                globalThis.__zenith_dispatch = async function(opJson) {
                    const op = JSON.parse(opJson);
                    const idx = op.actionId;
                    await globalThis.__zenith_host_storage_set("key_" + idx, "val_" + idx);
                    await globalThis.__zenith_host_cache_set("cache_" + idx, "val_" + idx, 60000);
                    const readBack = await globalThis.__zenith_host_storage_get("key_" + idx);
                    return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: readBack } });
                };
                """.trimIndent()

            val client = createClient(manifest, jsCode)
            val deferreds = (0 until 20).map { i ->
                async(Dispatchers.Default) {
                    client.invoke(ProviderWorkerOperation.ExecuteAction(i.toString()))
                }
            }

            val results = deferreds.awaitAll()
            assertEquals(20, results.size)
            results.forEach { res ->
                assertIs<ProviderWorkerResult.Success>(res)
            }

            client.dispose()
        }

    @Test
    fun testBookmarkImporter_dynamicallyQueriesSupportedExtensionsAndInstructions() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-importer"),
                name = "Test Importer",
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.IMPORT),
            )

            val jsCode =
                """
                globalThis.__zenith_bookmark_importer = {
                    supportedExtensions: [".csv", "tsv", ".JSON"],
                    instructions: [
                        { stepNumber: 1, title: "Export CSV", description: "Export your list in CSV format" }
                    ]
                };
                globalThis.__zenith_dispatch = async function(opJson) {
                    return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: "ok" } });
                };
                """.trimIndent()

            val client = createClient(manifest, jsCode)

            // Before invocation, static extraction or initial state is present
            // Trigger initialization
            val res = client.invoke(ProviderWorkerOperation.ExecuteAction("ping"))
            assertIs<ProviderWorkerResult.Success>(res)

            // After initialization, ready must have dynamically queried extensions and instructions
            assertEquals(listOf("csv", "tsv", "json"), client.ready.importExtensions)
            assertEquals(1, client.ready.importInstructions.size)
            assertEquals("Export CSV", client.ready.importInstructions[0].title)

            client.dispose()
        }

    @Test
    fun testHostFetchRateLimitSurfaces429AndRetryAfter() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-rate-limit"),
                name = "Test Rate Limit",
                version = "1.0.0",
                hosts = listOf("api.ratelimited.org"),
            )

            val mockEngine = MockEngine {
                respond(
                    content = "Rate limited by upstream",
                    status = HttpStatusCode.TooManyRequests,
                    headers = headersOf(HttpHeaders.RetryAfter, "5"),
                )
            }
            val broker = DefaultProviderWorkerBroker(
                manifest = manifest,
                engine = mockEngine,
                settingsRepository = InMemorySettings(),
                resilienceConfig = { delay = {} },
            )
            val jsCode =
                """
                globalThis.__zenith_dispatch = async function(opJson) {
                    var resp = await __zenith_host_fetch(JSON.stringify({
                        url: "https://api.ratelimited.org/data",
                        method: "GET"
                    }));
                    return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: resp } });
                };
                """.trimIndent()

            val client = QuickJsProviderClient(
                manifest = manifest,
                jsCode = jsCode,
                pool = pool,
                broker = broker,
            )

            try {
                val res = client.invoke(ProviderWorkerOperation.ExecuteAction("fetch_test"))
                assertIs<ProviderWorkerResult.Success>(res)
                val actionResult = assertIs<ProviderWorkerValue.ActionResult>(res.value)
                val jsonText = actionResult.result
                assertTrue(jsonText.contains("\"statusCode\":429"))
                assertTrue(jsonText.contains("\"retry-after\":\"5\""))
            } finally {
                client.dispose()
                broker.close()
            }
        }

    @Test
    fun testCatalogFilters_deserializesPolymorphicFiltersWithKindDiscriminator() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-filters"),
                name = "Filters Provider",
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.CATALOG),
            )
            val jsCode =
                """
                globalThis.__zenith_dispatch = async function() {
                    return JSON.stringify({
                        kind: "Success",
                        value: {
                            kind: "CatalogFilterList",
                            groups: [{
                                name: "Catalog",
                                filters: [
                                    { kind: "select", type: "select", id: "sort", name: "Sort", options: ["top", "rating"], defaultIndex: 0 },
                                    { kind: "multi_select", type: "multi_select", id: "genres", name: "Genres", options: ["Action"] }
                                ]
                            }]
                        }
                    });
                };
                """.trimIndent()
            val client = createClient(manifest, jsCode)
            try {
                val res = client.invoke(ProviderWorkerOperation.CatalogFilters)
                val success = assertIs<ProviderWorkerResult.Success>(res)
                val filterList = assertIs<ProviderWorkerValue.CatalogFilterList>(success.value)
                assertEquals(1, filterList.groups.size)
                assertEquals(2, filterList.groups[0].filters.size)
                assertIs<com.pilldev.zenith.provider.model.CatalogFilter.Select>(filterList.groups[0].filters[0])
                assertIs<com.pilldev.zenith.provider.model.CatalogFilter.MultiSelect>(filterList.groups[0].filters[1])
            } finally {
                client.dispose()
            }
        }

    @Test
    fun testStreamExtractorCapability_registersExtractorNameEagerly() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("kodik"),
                name = "Kodik",
                version = "1.0.0",
                capabilities = setOf(ProviderCapability.STREAM_EXTRACTOR),
            )
            val client = createClient(manifest, "globalThis.__zenith_dispatch = async function() { return '{}'; };")
            try {
                assertEquals(listOf("kodik"), client.ready.streamExtractorNames)
            } finally {
                client.dispose()
            }
        }

    @Test
    fun testHostFetch_preservesMultipleSetCookieHeaders() =
        runTest {
            val manifest = PluginManifest(
                id = ProviderId("test-cookies"),
                name = "Cookies Provider",
                version = "1.0.0",
                hosts = listOf("auth.example.org"),
            )
            val mockEngine = MockEngine {
                respond(
                    content = "ok",
                    status = HttpStatusCode.OK,
                    headers = io.ktor.http.headers {
                        append(HttpHeaders.SetCookie, "PHPSESSID=abc; Path=/")
                        append(HttpHeaders.SetCookie, "dle_user_id=42; Path=/")
                    },
                )
            }
            val broker = DefaultProviderWorkerBroker(
                manifest = manifest,
                engine = mockEngine,
                settingsRepository = InMemorySettings(),
            )
            val jsCode =
                """
                globalThis.__zenith_dispatch = async function() {
                    var resp = await __zenith_host_fetch(JSON.stringify({ url: "https://auth.example.org/login", method: "GET" }));
                    return JSON.stringify({ kind: "Success", value: { kind: "ActionResult", result: resp } });
                };
                """.trimIndent()
            val client = QuickJsProviderClient(manifest, jsCode, pool, broker)
            try {
                val res = client.invoke(ProviderWorkerOperation.ExecuteAction("cookies"))
                val success = assertIs<ProviderWorkerResult.Success>(res)
                val body = assertIs<ProviderWorkerValue.ActionResult>(success.value).result
                assertTrue(body.contains("PHPSESSID=abc"))
                assertTrue(body.contains("dle_user_id=42"))
            } finally {
                client.dispose()
                broker.close()
            }
        }
}
