package com.pilldev.zenith.data.loader

import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.ipc.ProviderBrokerOperation
import com.pilldev.zenith.provider.ipc.ProviderBrokerResult
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderSettingSpec
import com.pilldev.zenith.provider.model.SettingType
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class DefaultProviderWorkerBrokerTest {
    @Test
    fun `redirects are resolved and checked against declared hosts`() =
        runBlocking<Unit> {
            val requests = mutableListOf<HttpRequestData>()
            val engine = MockEngine { request ->
                requests += request
                if (requests.size == 1) {
                    respond(
                        content = ByteArray(0),
                        status = HttpStatusCode.Found,
                        headers = headersOf(HttpHeaders.Location, "/next"),
                    )
                } else {
                    respond(content = "complete")
                }
            }
            val broker = broker(engine)

            try {
                val response = broker.handle(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/start",
                        method = "GET",
                    ),
                    requestBody = null,
                )

                assertIs<ProviderBrokerResult.HttpResponse>(
                    response.result,
                    (response.result as? ProviderBrokerResult.Failed)?.message,
                )
                assertEquals(listOf("/start", "/next"), requests.map { it.url.encodedPath })
                assertEquals("complete", response.responseBody?.decodeToString())
            } finally {
                broker.close()
            }
        }

    @Test
    fun `redirect to a host outside the manifest is rejected before another request`() =
        runBlocking<Unit> {
            var requestCount = 0
            val engine = MockEngine {
                requestCount += 1
                respond(
                    content = ByteArray(0),
                    status = HttpStatusCode.Found,
                    headers = headersOf(HttpHeaders.Location, "https://outside.example/private"),
                )
            }
            val broker = broker(engine)

            try {
                val response = broker.handle(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/start",
                        method = "GET",
                    ),
                    requestBody = null,
                )

                assertIs<ProviderBrokerResult.Failed>(response.result)
                assertEquals(1, requestCount, (response.result as ProviderBrokerResult.Failed).message)
            } finally {
                broker.close()
            }
        }

    @Test
    fun `cross-origin redirects do not forward authorization or cookies`() =
        runBlocking<Unit> {
            var redirectedAuthorization: String? = null
            var redirectedCookie: String? = null
            var requestCount = 0
            val engine = MockEngine { request ->
                requestCount += 1
                if (requestCount == 1) {
                    respond(
                        content = ByteArray(0),
                        status = HttpStatusCode.TemporaryRedirect,
                        headers = headersOf(HttpHeaders.Location, "https://cdn.example/media"),
                    )
                } else {
                    redirectedAuthorization = request.headers[HttpHeaders.Authorization]
                    redirectedCookie = request.headers[HttpHeaders.Cookie]
                    respond(content = "video")
                }
            }
            val broker = broker(engine, hosts = listOf("allowed.example", "cdn.example"))

            try {
                val response = broker.handle(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/start",
                        method = "GET",
                        headers = mapOf(
                            HttpHeaders.Authorization to listOf("Bearer secret"),
                            HttpHeaders.Cookie to listOf("session=secret"),
                        ),
                    ),
                    requestBody = null,
                )

                assertIs<ProviderBrokerResult.HttpResponse>(
                    response.result,
                    (response.result as? ProviderBrokerResult.Failed)?.message,
                )
                assertNull(redirectedAuthorization)
                assertNull(redirectedCookie)
            } finally {
                broker.close()
            }
        }

    @Test
    fun `settings must be declared and match their schema`() =
        runBlocking<Unit> {
            val settings = InMemorySettings()
            val broker = broker(
                engine = MockEngine { respond(content = "unused") },
                settingsRepository = settings,
                settingsSchema = listOf(
                    ProviderSettingSpec(
                        key = "enabled",
                        label = "Enabled",
                        type = SettingType.BOOLEAN,
                    ),
                ),
            )

            try {
                assertEquals(emptyMap(), broker.settingsSnapshot())
                val invalidValue = broker.handle(
                    ProviderBrokerOperation.SetSetting("enabled", "perhaps"),
                    requestBody = null,
                )
                val undeclaredKey = broker.handle(
                    ProviderBrokerOperation.SetSetting("private", "value"),
                    requestBody = null,
                )
                val validValue = broker.handle(
                    ProviderBrokerOperation.SetSetting("enabled", "true"),
                    requestBody = null,
                )

                assertIs<ProviderBrokerResult.Failed>(invalidValue.result)
                assertIs<ProviderBrokerResult.Failed>(undeclaredKey.result)
                assertEquals(ProviderBrokerResult.UnitResult, validValue.result)
                assertEquals("true", settings.getSetting(PROVIDER_ID, "enabled"))
                assertEquals(mapOf("enabled" to "true"), broker.settingsSnapshot())
            } finally {
                broker.close()
            }
        }

    @Test
    fun `actions are not exposed as settings and mirrors remain allowlisted`() =
        runBlocking<Unit> {
            val settings = InMemorySettings().apply {
                setSetting(PROVIDER_ID, "mirror", "https://allowed.example")
                setSetting(PROVIDER_ID, "ping", "must-not-be-exposed")
            }
            val broker = broker(
                engine = MockEngine { respond(content = "unused") },
                settingsRepository = settings,
                settingsSchema = listOf(
                    ProviderSettingSpec(
                        key = "mirror",
                        label = "Mirror",
                        type = SettingType.MIRROR_LIST,
                        defaultMirrors = listOf("https://allowed.example"),
                        allowCustom = false,
                    ),
                    ProviderSettingSpec(
                        key = "ping",
                        label = "Test connection",
                        type = SettingType.ACTION,
                        actionId = "ping",
                    ),
                ),
            )

            try {
                assertEquals(mapOf("mirror" to "https://allowed.example"), broker.settingsSnapshot())
                assertIs<ProviderBrokerResult.Failed>(
                    broker.handle(ProviderBrokerOperation.GetSetting("ping"), requestBody = null).result,
                )
                assertEquals(
                    ProviderBrokerResult.UnitResult,
                    broker
                        .handle(
                            ProviderBrokerOperation.SetSetting("mirror", "https://allowed.example"),
                            requestBody = null,
                        ).result,
                )
                assertIs<ProviderBrokerResult.Failed>(
                    broker
                        .handle(
                            ProviderBrokerOperation.SetSetting("mirror", "https://outside.example"),
                            requestBody = null,
                        ).result,
                )
            } finally {
                broker.close()
            }
        }

    @Test
    fun `providerMode is allowlisted and defaults to first supported mode`() =
        runBlocking<Unit> {
            val settings = InMemorySettings()
            val broker = DefaultProviderWorkerBroker(
                manifest = PluginManifest(
                    id = PROVIDER_ID,
                    name = "Dual mode test",
                    version = "1.0",
                    hosts = listOf("allowed.example"),
                    supportedModes = listOf("API", "SCRAPING"),
                ),
                engine = MockEngine { respond(content = "ok") },
                settingsRepository = settings,
            )

            try {
                assertEquals(mapOf("providerMode" to "API"), broker.settingsSnapshot())
                val getResp = broker.handle(ProviderBrokerOperation.GetSetting("providerMode"), requestBody = null)
                assertEquals(ProviderBrokerResult.Setting("API"), getResp.result)

                val setResp = broker.handle(
                    ProviderBrokerOperation.SetSetting("providerMode", "SCRAPING"),
                    requestBody = null,
                )
                assertEquals(ProviderBrokerResult.UnitResult, setResp.result)
                assertEquals("SCRAPING", settings.getSetting(PROVIDER_ID, "providerMode"))

                val invalidResp = broker.handle(
                    ProviderBrokerOperation.SetSetting("providerMode", "INVALID"),
                    requestBody = null,
                )
                assertIs<ProviderBrokerResult.Failed>(invalidResp.result)
            } finally {
                broker.close()
            }
        }

    @Test
    fun `corrupted providerMode in settings falls back to default mode without failing`() =
        runBlocking<Unit> {
            val settings = InMemorySettings().apply {
                setSetting(PROVIDER_ID, "providerMode", "MALFORMED_NONEXISTENT_MODE")
            }
            val broker = DefaultProviderWorkerBroker(
                manifest = PluginManifest(
                    id = PROVIDER_ID,
                    name = "Dual mode corrupted test",
                    version = "1.0",
                    hosts = listOf("allowed.example"),
                    supportedModes = listOf("API", "SCRAPING"),
                ),
                engine = MockEngine { respond(content = "ok") },
                settingsRepository = settings,
            )

            try {
                assertEquals(mapOf("providerMode" to "API"), broker.settingsSnapshot())
                val getResp = broker.handle(ProviderBrokerOperation.GetSetting("providerMode"), requestBody = null)
                assertEquals(ProviderBrokerResult.Setting("API"), getResp.result)
            } finally {
                broker.close()
            }
        }

    @Test
    fun `oversized declared response body is rejected`() =
        runBlocking<Unit> {
            val engine = MockEngine {
                respond(
                    content = ByteArray(MAX_HTTP_BODY_BYTES + 1),
                    headers = headersOf(HttpHeaders.ContentLength, (MAX_HTTP_BODY_BYTES + 1).toString()),
                )
            }
            val broker = broker(engine)

            try {
                val response = broker.handle(
                    ProviderBrokerOperation.HttpRequest(
                        url = "https://allowed.example/large",
                        method = "GET",
                    ),
                    requestBody = null,
                )

                assertIs<ProviderBrokerResult.Failed>(response.result)
            } finally {
                broker.close()
            }
        }

    @Test
    fun `caller cancellation is propagated rather than converted into a broker failure`() =
        runBlocking<Unit> {
            val broker = broker(
                MockEngine {
                    awaitCancellation()
                },
            )

            try {
                assertFailsWith<TimeoutCancellationException> {
                    withTimeout(100) {
                        broker.handle(
                            ProviderBrokerOperation.HttpRequest(
                                url = "https://allowed.example/slow",
                                method = "GET",
                            ),
                            requestBody = null,
                        )
                    }
                }
            } finally {
                broker.close()
            }
        }

    private fun broker(
        engine: MockEngine,
        hosts: List<String> = listOf("allowed.example"),
        settingsRepository: ProviderSettingsRepository = InMemorySettings(),
        settingsSchema: List<ProviderSettingSpec> = emptyList(),
    ): DefaultProviderWorkerBroker =
        DefaultProviderWorkerBroker(
            manifest = PluginManifest(
                id = PROVIDER_ID,
                name = "Broker test",
                version = "1.0",
                hosts = hosts,
                settingsSchema = settingsSchema,
            ),
            engine = engine,
            settingsRepository = settingsRepository,
        )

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
        ): Flow<String?> = flowOf(getSetting(providerId, key, defaultValue))
    }

    private companion object {
        val PROVIDER_ID = ProviderId("broker-test")
        const val MAX_HTTP_BODY_BYTES = 8 * 1024 * 1024
    }
}
