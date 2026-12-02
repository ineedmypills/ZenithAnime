package com.pilldev.zenith.feature.settings.ui.categories.providers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConnectedRepositoryCardTest {
    @Test
    fun deriveRepoDisplayNamePrefersCatalogNameWhenPresent() {
        val name = deriveRepoDisplayName(
            url = "https://example.com/custom/index.json",
            catalogName = "Anime Extras Repository",
        )
        assertEquals("Anime Extras Repository", name)
    }

    @Test
    fun deriveRepoDisplayNameExtractsCleanHostAndPathForCustomUrls() {
        val nameWithNestedPath = deriveRepoDisplayName(
            url = "https://my-domain.org/plugins/community/index.json",
            catalogName = null,
        )
        assertEquals("community (my-domain.org)", nameWithNestedPath)

        val nameWithRootIndex = deriveRepoDisplayName(
            url = "https://hub.example.com/index.json",
            catalogName = null,
        )
        assertEquals("hub.example.com", nameWithRootIndex)
    }

    @Test
    fun repoStatusModelsHoldAppropriateState() {
        val loading: RepoStatus = RepoStatus.Loading
        assertTrue(loading is RepoStatus.Loading)

        val ready = RepoStatus.Ready(
            pluginCount = 15,
            description = "Community plugins",
            iconUrl = "https://example.com/icon.png",
        )
        assertEquals(15, ready.pluginCount)
        assertEquals("Community plugins", ready.description)
        assertEquals("https://example.com/icon.png", ready.iconUrl)

        val error = RepoStatus.Error("HTTP 404 Not Found")
        assertEquals("HTTP 404 Not Found", error.message)
    }

    @Test
    fun concurrentInstallationTrackingMaintainsIndependentStates() {
        val providerA = com.pilldev.zenith.provider.model
            .ProviderId("provider-a")
        val providerB = com.pilldev.zenith.provider.model
            .ProviderId("provider-b")
        var installingIds = setOf<com.pilldev.zenith.provider.model.ProviderId>()

        // Starting A
        installingIds = installingIds + providerA
        assertTrue(installingIds.contains(providerA))
        assertTrue(!installingIds.contains(providerB))

        // Starting B while A is running
        installingIds = installingIds + providerB
        assertTrue(installingIds.contains(providerA))
        assertTrue(installingIds.contains(providerB))

        // A completes while B is still running
        installingIds = installingIds - providerA
        assertTrue(!installingIds.contains(providerA))
        assertTrue(installingIds.contains(providerB))

        // B completes
        installingIds = installingIds - providerB
        assertTrue(installingIds.isEmpty())
    }
}
