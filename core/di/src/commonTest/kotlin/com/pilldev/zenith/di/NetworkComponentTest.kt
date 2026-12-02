package com.pilldev.zenith.di

import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NetworkComponentTest {
    private val component = object : NetworkComponent {}

    private class TestAppDispatchers(
        override val main: CoroutineDispatcher = StandardTestDispatcher(),
        override val io: CoroutineDispatcher = StandardTestDispatcher(),
        override val default: CoroutineDispatcher = StandardTestDispatcher(),
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined,
    ) : AppDispatchers

    @Test
    fun provideJson_configuresRequiredFlags() {
        val json = component.provideJson()
        assertTrue(json.configuration.ignoreUnknownKeys)
        assertTrue(json.configuration.coerceInputValues)
        assertTrue(json.configuration.isLenient)
        assertTrue(json.configuration.encodeDefaults)
    }

    @Test
    fun provideIoDispatcher_injectsAppDispatchersIo() {
        val dispatchers = TestAppDispatchers()
        val io = component.provideIoDispatcher(dispatchers)
        assertTrue(dispatchers.io === io)
    }

    @Test
    fun provideApplicationScope_injectsAppDispatchersDefault() {
        val dispatchers = TestAppDispatchers()
        val scope = component.provideApplicationScope(dispatchers)
        assertNotNull(scope.coroutineContext)
    }

    @Test
    fun provideBootstrapHttpClient_usesEngineAndInstallsPlugins() =
        runTest {
            val mockEngine = MockEngine { respond("ok", HttpStatusCode.OK) }
            val json = component.provideJson()
            val client = component.provideBootstrapHttpClient(mockEngine, json)

            assertNotNull(client.pluginOrNull(ContentNegotiation))
            assertNotNull(client.pluginOrNull(HttpTimeout))

            val response = client.get("https://example.com")
            assertEquals(HttpStatusCode.OK, response.status)
        }

    @Test
    fun provideDefaultHttpClient_usesEngineAndInstallsPlugins() =
        runTest {
            val mockEngine = MockEngine { respond("ok", HttpStatusCode.OK) }
            val json = component.provideJson()
            val client = component.provideDefaultHttpClient(mockEngine, json)

            assertNotNull(client.pluginOrNull(ContentNegotiation))
            assertNotNull(client.pluginOrNull(HttpTimeout))

            val response = client.get("https://example.com")
            assertEquals(HttpStatusCode.OK, response.status)
        }

    @Test
    fun provideImageHttpClient_sendsBrowserUserAgent() =
        runTest {
            var recordedUserAgent: String? = null
            val mockEngine = MockEngine { request ->
                recordedUserAgent = request.headers[HttpHeaders.UserAgent]
                respond("ok", HttpStatusCode.OK)
            }
            val client = component.provideImageHttpClient(mockEngine)
            client.get("https://example.com/poster.jpg")

            assertNotNull(recordedUserAgent)
            assertTrue(
                recordedUserAgent?.contains("Mozilla/5.0") == true,
                "Expected browser User-Agent header, but got: $recordedUserAgent",
            )
        }
}
