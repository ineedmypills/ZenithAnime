package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.testing.FakeProviderSettingsRepository
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.ipc.ProviderWorkerAdapter
import com.pilldev.zenith.provider.ipc.ProviderWorkerClient
import com.pilldev.zenith.provider.ipc.ProviderWorkerFailureCode
import com.pilldev.zenith.provider.ipc.ProviderWorkerMessage
import com.pilldev.zenith.provider.ipc.ProviderWorkerOperation
import com.pilldev.zenith.provider.ipc.ProviderWorkerResult
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DefaultProviderRegistryTest {
    @Test
    fun workerAdapterIsExposedOnlyForDeclaredCapabilities() {
        val manifest = PluginManifest(
            id = ProviderId("remote"),
            name = "Remote",
            version = "1",
            capabilities = setOf(ProviderCapability.CATALOG, ProviderCapability.STREAM_EXTRACTOR),
        )
        val client = object : ProviderWorkerClient {
            override val ready = ProviderWorkerMessage.Ready(
                manifest = manifest,
                streamExtractorNames = listOf("remote-extractor"),
            )

            override suspend fun invoke(operation: ProviderWorkerOperation): ProviderWorkerResult = ProviderWorkerResult.Failed(ProviderWorkerFailureCode.INVALID_REQUEST, "Not used")

            override suspend fun importBackup(data: ByteArray): ProviderWorkerResult = ProviderWorkerResult.Failed(ProviderWorkerFailureCode.INVALID_REQUEST, "Not used")

            override suspend fun dispose() = Unit
        }
        val adapter = ProviderWorkerAdapter(client, manifest)
        val registry = DefaultProviderRegistry(initialProviders = listOf(adapter))

        assertEquals(listOf(adapter), registry.catalogProviders())
        assertTrue(registry.mediaSourceProviders().isEmpty())
        assertEquals(listOf("remote-extractor"), registry.streamExtractors().map { it.name })
    }

    private class InitializationTrackingProvider(
        private val failInitialization: Boolean = false,
        private val failDisposal: Boolean = false,
    ) : ZenithProvider {
        override val manifest = PluginManifest(
            id = ProviderId("tracking"),
            name = "Tracking",
            version = "1.0.0",
        )
        var initializationCount = 0
        var disposalCount = 0

        override suspend fun initialize(context: ProviderContext) {
            initializationCount += 1
            if (failInitialization) error("Initialization failed")
            kotlinx.coroutines.yield()
        }

        override suspend fun dispose() {
            disposalCount += 1
            if (failDisposal) error("Disposal failed")
        }
    }

    @Test
    fun concurrentRegistrationInitializesOneInstanceOnce() =
        runTest {
            val client = HttpClient(MockEngine { respond("") })
            try {
                val registry = DefaultProviderRegistry(
                    client = client,
                    settings = FakeProviderSettingsRepository(),
                )
                val provider = InitializationTrackingProvider()

                coroutineScope {
                    List(20) { async { registry.register(provider) } }.forEach { it.await() }
                }

                assertEquals(1, provider.initializationCount)
                assertEquals(listOf(provider), registry.providers.value.toList())
            } finally {
                client.close()
            }
        }

    @Test
    fun failedInitializationDoesNotPublishProvider() =
        runTest {
            val client = HttpClient(MockEngine { respond("") })
            try {
                val registry = DefaultProviderRegistry(
                    client = client,
                    settings = FakeProviderSettingsRepository(),
                )

                assertFailsWith<IllegalStateException> {
                    registry.register(InitializationTrackingProvider(failInitialization = true))
                }
                assertEquals(emptyList(), registry.providers.value)
            } finally {
                client.close()
            }
        }

    @Test
    fun unregisterDisposesProviderAfterRemovingIt() =
        runTest {
            val client = HttpClient(MockEngine { respond("") })
            try {
                val registry = DefaultProviderRegistry(
                    client = client,
                    settings = FakeProviderSettingsRepository(),
                )
                val provider = InitializationTrackingProvider()
                registry.register(provider)

                registry.unregister(provider.manifest.id)

                assertEquals(1, provider.disposalCount)
                assertEquals(emptyList(), registry.providers.value)
            } finally {
                client.close()
            }
        }

    @Test
    fun registeringReplacementDisposesPreviousProvider() =
        runTest {
            val client = HttpClient(MockEngine { respond("") })
            try {
                val registry = DefaultProviderRegistry(
                    client = client,
                    settings = FakeProviderSettingsRepository(),
                )
                val oldProvider = InitializationTrackingProvider()
                val newProvider = InitializationTrackingProvider()
                registry.register(oldProvider)

                registry.register(newProvider)

                assertEquals(1, oldProvider.disposalCount)
                assertEquals(0, newProvider.disposalCount)
                assertEquals(listOf(newProvider), registry.providers.value.toList())
            } finally {
                client.close()
            }
        }

    @Test
    fun disposalFailureDoesNotRestoreRemovedProvider() =
        runTest {
            val client = HttpClient(MockEngine { respond("") })
            try {
                val registry = DefaultProviderRegistry(
                    client = client,
                    settings = FakeProviderSettingsRepository(),
                )
                val provider = InitializationTrackingProvider(failDisposal = true)
                registry.register(provider)

                registry.unregister(provider.manifest.id)

                assertEquals(1, provider.disposalCount)
                assertEquals(emptyList(), registry.providers.value)
            } finally {
                client.close()
            }
        }
}
