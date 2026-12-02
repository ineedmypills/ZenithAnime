package com.pilldev.zenith.data.network

import com.pilldev.zenith.data.context.DefaultProviderContext
import com.pilldev.zenith.domain.testing.FakeProviderSettingsRepository
import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HostFilterPluginTest {
    @Test
    fun testHostAllowListMatcher() {
        val allowed = listOf("example.com", "*.example.com", "exact.domain.org")

        assertTrue(HostAllowListMatcher.isHostAllowed("example.com", allowed))
        assertTrue(HostAllowListMatcher.isHostAllowed("example.com", allowed))
        assertTrue(HostAllowListMatcher.isHostAllowed("api.example.com", allowed))
        assertTrue(HostAllowListMatcher.isHostAllowed("sub.api.example.com", allowed))
        assertTrue(HostAllowListMatcher.isHostAllowed("exact.domain.org", allowed))

        assertFalse(HostAllowListMatcher.isHostAllowed("evil.com", allowed))
        assertFalse(HostAllowListMatcher.isHostAllowed("otherprovider.example", allowed))
        assertFalse(HostAllowListMatcher.isHostAllowed("sub.exact.domain.org", allowed))
    }

    @Test
    fun testHostFilterPluginAllowsPermittedHost() =
        runTest {
            val mockEngine = MockEngine { respond("OK", HttpStatusCode.OK) }
            val client = HttpClient(mockEngine) {
                install(HostFilterPlugin) {
                    providerId = ProviderId("provider_a")
                    allowedHosts = listOf("example.com", "*.example.com")
                }
            }

            val response = client.get("https://example.com/api/list")
            assertEquals(HttpStatusCode.OK, response.status)
        }

    @Test
    fun testHostFilterPluginBlocksUnlistedHost() =
        runTest {
            val mockEngine = MockEngine { respond("OK", HttpStatusCode.OK) }
            val client = HttpClient(mockEngine) {
                install(HostFilterPlugin) {
                    providerId = ProviderId("provider_a")
                    allowedHosts = listOf("example.com")
                }
            }

            assertFailsWith<HostAccessDeniedException> {
                client.get("https://malicious.site/leak")
            }
        }

    @Test
    fun providerContextBlocksAllHostsWhenManifestAllowListIsEmpty() =
        runTest {
            val rawClient = HttpClient(MockEngine { respond("unexpected", HttpStatusCode.OK) })
            val context = DefaultProviderContext(
                providerId = ProviderId("no_hosts_provider"),
                rawHttpClient = rawClient,
                settingsRepository = FakeProviderSettingsRepository(),
            )

            assertFailsWith<HostAccessDeniedException> {
                context.httpClient.get("https://unlisted.example/resource")
            }
        }
}
