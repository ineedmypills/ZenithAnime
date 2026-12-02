package com.pilldev.zenith.feature.settings.component

import app.cash.turbine.test
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.pilldev.zenith.domain.testing.FakeMirrorRepository
import com.pilldev.zenith.domain.testing.FakeProviderRegistry
import com.pilldev.zenith.domain.testing.FakeProviderSettingsRepository
import com.pilldev.zenith.provider.BaseZenithProvider
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMirrorSpec
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import com.pilldev.zenith.ui.system.SystemStatusManager
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProviderSettingsComponentTest {
    private lateinit var providerSettings: FakeProviderSettingsRepository
    private lateinit var mirrorRepository: FakeMirrorRepository
    private lateinit var providerRegistry: FakeProviderRegistry
    private lateinit var systemStatusManager: SystemStatusManager
    private lateinit var component: ProviderSettingsComponent

    private val testProvider = object : BaseZenithProvider() {
        override val manifest = PluginManifest(
            id = ProviderId("test_provider"),
            name = "Test Provider",
            version = "1.0.0",
        )

        override suspend fun test(context: ProviderContext): ProviderTestResult = ProviderTestResult.Success("Test successful")

        override suspend fun executeAction(
            actionId: String,
            context: ProviderContext,
        ): ProviderResult<String> =
            if (actionId == "ping") {
                ProviderResult.Success("pong")
            } else {
                ProviderResult.Failure("Unknown action")
            }
    }

    @BeforeTest
    fun setUp() {
        val lifecycle = LifecycleRegistry()
        providerSettings = FakeProviderSettingsRepository()
        mirrorRepository = FakeMirrorRepository()
        providerRegistry = FakeProviderRegistry(listOf(testProvider))
        systemStatusManager = SystemStatusManager()

        component = DefaultProviderSettingsComponent(
            componentContext = DefaultComponentContext(lifecycle = lifecycle),
            providerId = "test_provider",
            providerSettingsRepository = providerSettings,
            mirrorRepository = mirrorRepository,
            providerRegistry = providerRegistry,
            systemStatusManager = systemStatusManager,
        )
    }

    @Test
    fun `component locates provider from registry by id`() {
        assertEquals("test_provider", component.providerId)
        val provider = component.provider
        assertNotNull(provider)
        assertEquals(ProviderId("test_provider"), provider.manifest.id)
        assertFalse(component.isDebug)
    }

    @Test
    fun `setting persistence and observation operates reactively`() =
        runTest {
            component.observeSetting("test_key", "default_val").test {
                assertEquals("default_val", awaitItem())

                component.setSetting("test_key", "updated_val")
                assertEquals("updated_val", awaitItem())

                assertEquals("updated_val", providerSettings.getSetting(ProviderId("test_provider"), "test_key", null))
            }
        }

    @Test
    fun `getMirrors retrieves mirrors from repository`() {
        mirrorRepository.setCustomMirrorsForProvider(
            "test_provider",
            listOf(
                ProviderMirrorSpec("https://mirror1.example.com", "Mirror 1"),
                ProviderMirrorSpec("https://mirror2.example.com", "Mirror 2"),
            ),
        )

        val mirrors = component.getMirrors()
        assertEquals(2, mirrors.size)
        assertEquals("https://mirror1.example.com", mirrors[0].url)
        assertEquals("https://mirror2.example.com", mirrors[1].url)
    }

    @Test
    fun `mirror operations proxy directly through domain repository`() =
        runTest {
            component.isAutoMirror().test {
                assertTrue(awaitItem())
                component.setAutoMirror(false)
                assertFalse(awaitItem())
            }

            component.getManualMirror().test {
                assertEquals(null, awaitItem())
                component.setManualMirror("https://custom.mirror")
                assertEquals("https://custom.mirror", awaitItem())
            }
        }
}
