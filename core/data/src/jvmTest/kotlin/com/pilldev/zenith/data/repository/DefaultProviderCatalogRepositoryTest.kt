package com.pilldev.zenith.data.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.model.ProviderCapability
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DefaultProviderCatalogRepositoryTest {
    private val dispatchers = object : AppDispatchers {
        override val main = Dispatchers.Unconfined
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val unconfined = Dispatchers.Unconfined
    }

    @Test
    fun fetchCatalogDecodesTorrentAliasAndUnknownCapabilitiesResiliently() =
        runTest {
            val payload =
                """
                {
                    "version": 1,
                    "name": "Zenith Community Repository",
                    "description": "Официальный репозиторий плагинов сообщества Zenith",
                    "icon": "https://example.com/icon.png",
                    "extraField": "should_be_ignored",
                    "providers": [
                        {
                            "id": "tracker_c",
                            "name": "TrackerC",
                            "version": "1.0.0",
                            "capabilities": ["TORRENT", "FUTURE_CAPABILITY"],
                            "entryClass": "com.pilldev.zenith.providers.builtin.provider.TrackerCTracker"
                        },
                        {
                            "id": "provider_c",
                            "name": "ProviderC",
                            "version": "1.0.0",
                            "capabilities": ["MEDIA_SOURCE", "TRACKER"],
                            "entryClass": "com.pilldev.zenith.providers.builtin.provider.AniLibertyProvider"
                        }
                    ]
                }
                """.trimIndent()

            val mockEngine = MockEngine {
                respond(
                    content = payload,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
            val repository = DefaultProviderCatalogRepository(
                httpClient = HttpClient(mockEngine),
                appDispatchers = dispatchers,
            )

            val result = repository.fetchCatalog("https://example.com/index.json")
            assertTrue(result is Either.Right)
            val catalog = result.value
            assertEquals(1, catalog.version)
            assertEquals("Zenith Community Repository", catalog.name)
            assertEquals("Официальный репозиторий плагинов сообщества Zenith", catalog.description)
            assertEquals("https://example.com/icon.png", catalog.icon)
            assertEquals(2, catalog.providers.size)

            val tracker_c = catalog.providers.first { it.id.value == "tracker_c" }
            assertTrue(tracker_c.capabilities.contains(ProviderCapability.TORRENT_SOURCE))
            assertTrue(tracker_c.capabilities.contains(ProviderCapability.UNKNOWN))

            val provider_c = catalog.providers.first { it.id.value == "provider_c" }
            assertTrue(provider_c.capabilities.contains(ProviderCapability.MEDIA_SOURCE))
            assertTrue(provider_c.capabilities.contains(ProviderCapability.TRACKER))
        }

    @Test
    fun fetchCatalogReturnsDomainErrorOnHttpFailure() =
        runTest {
            val mockEngine = MockEngine {
                respondError(HttpStatusCode.NotFound)
            }
            val repository = DefaultProviderCatalogRepository(
                httpClient = HttpClient(mockEngine),
                appDispatchers = dispatchers,
            )

            val result = repository.fetchCatalog("https://example.com/missing.json")
            assertTrue(result is Either.Left)
            assertTrue(result.value is DomainError.Network)
        }

    @Test
    fun fetchCatalogHandlesExceptionWithNullMessageGracefully() =
        runTest {
            val mockEngine = MockEngine {
                throw java.net.UnknownHostException()
            }
            val repository = DefaultProviderCatalogRepository(
                httpClient = HttpClient(mockEngine),
                appDispatchers = dispatchers,
            )

            val result = repository.fetchCatalog("https://invalid-host.example.com/index.json")
            assertTrue(result is Either.Left)
            val error = result.value as DomainError.Network
            assertTrue(!error.message.contains("null"))
            assertTrue(error.message.contains("UnknownHostException"))
        }

    @Test
    fun fetchCatalogFallsBackToIndexJsonWhenRootReturnsHtml() =
        runTest {
            val payload =
                """
                {
                    "version": 2,
                    "name": "Zenith Community Repository",
                    "icon": "icon.png",
                    "providers": [
                        {
                            "id": "anilibria",
                            "name": "AniLibria",
                            "version": "1.1.0",
                            "icon": "icons/anilibria.svg",
                            "capabilities": ["MEDIA_SOURCE"],
                            "artifact": {
                                "url": "anilibria.zpk",
                                "sha256": "abc123"
                            }
                        }
                    ]
                }
                """.trimIndent()

            val requestedUrls = mutableListOf<String>()
            val mockEngine = MockEngine { request ->
                val url = request.url.toString()
                requestedUrls += url
                if (url.endsWith("/index.json")) {
                    respond(
                        content = payload,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else {
                    respond(
                        content = "<!DOCTYPE html><html><body>Zenith Storefront</body></html>",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "text/html"),
                    )
                }
            }
            val repository = DefaultProviderCatalogRepository(
                httpClient = HttpClient(mockEngine),
                appDispatchers = dispatchers,
            )

            val result = repository.fetchCatalog("https://zenithanimeorg.github.io/zenith-providers/")
            assertTrue(result is Either.Right)
            assertEquals(
                listOf(
                    "https://zenithanimeorg.github.io/zenith-providers/",
                    "https://zenithanimeorg.github.io/zenith-providers/index.json",
                ),
                requestedUrls,
            )
            val catalog = result.value
            assertEquals("https://zenithanimeorg.github.io/zenith-providers/icon.png", catalog.icon)
            val provider = catalog.providers.single()
            assertEquals("https://zenithanimeorg.github.io/zenith-providers/icons/anilibria.svg?v=1.1.0", provider.icon)
            assertEquals("https://zenithanimeorg.github.io/zenith-providers/anilibria.zpk", provider.artifact?.url)
        }

    @Test
    fun fetchCatalogFallsBackToIndexJsonWhenRootHasNoTrailingSlash() =
        runTest {
            val payload =
                """
                {
                    "version": 2,
                    "name": "Zenith Community Repository",
                    "providers": []
                }
                """.trimIndent()

            val requestedUrls = mutableListOf<String>()
            val mockEngine = MockEngine { request ->
                val url = request.url.toString()
                requestedUrls += url
                if (url == "https://zenithanimeorg.github.io/zenith-providers/index.json") {
                    respond(
                        content = payload,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else {
                    respondError(HttpStatusCode.NotFound)
                }
            }
            val repository = DefaultProviderCatalogRepository(
                httpClient = HttpClient(mockEngine),
                appDispatchers = dispatchers,
            )

            val result = repository.fetchCatalog("https://zenithanimeorg.github.io/zenith-providers")
            assertTrue(result is Either.Right)
            assertEquals(
                listOf(
                    "https://zenithanimeorg.github.io/zenith-providers",
                    "https://zenithanimeorg.github.io/zenith-providers/index.json",
                ),
                requestedUrls,
            )
        }
}
