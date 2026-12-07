package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.pilldev.zenith.domain.model.DeviceCapabilities
import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.provider.model.CatalogRatingTier
import com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities
import com.pilldev.zenith.ui.theme.ZenithTheme
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsCompatibilityUiTest {
    private fun collectSemanticsNodes(
        width: Int = 900,
        height: Int = 1200,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ): List<SemanticsNode> {
        val scene = ImageComposeScene(
            width = width,
            height = height,
            density = Density(1f),
            content = content,
        )
        return try {
            scene.render()
            val root = scene.semanticsOwners.first().rootSemanticsNode
            flatten(root)
        } finally {
            scene.close()
        }
    }

    private fun flatten(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap { flatten(it) }

    private fun List<SemanticsNode>.findByTag(tag: String): SemanticsNode? =
        firstOrNull { it.config.getOrNull(SemanticsProperties.TestTag) == tag }

    @Test
    fun shikimoriApiShowsAdultToggleOnlyWhenMaxRatingIsRPlus() {
        val shikimoriPolicy = CatalogContentPolicy(
            supportsAgeRating = true,
            ratingTiers = listOf(
                CatalogRatingTier("g", "G", allowsAdultToggle = false),
                CatalogRatingTier("pg_13", "PG-13", allowsAdultToggle = false),
                CatalogRatingTier("r", "R-17", allowsAdultToggle = false),
                CatalogRatingTier("r_plus", "R+", allowsAdultToggle = true),
            ),
            supportsAdultToggle = true,
        )

        val nodesPg13 = collectSemanticsNodes {
            CompositionLocalProvider(LocalDeviceCapabilities provides DeviceCapabilities.defaultAndroidPhone()) {
                ZenithTheme {
                    CatalogProvidersTabContent(
                        providers = emptyList(),
                        selectedId = "shikimori",
                        onSelect = {},
                        currentRatingTitle = "PG-13",
                        onRatingClick = {},
                        showHentai = false,
                        onToggleShowHentai = {},
                        onNavigateToProviderSettings = {},
                        onRequestUninstall = {},
                        onOpenStore = {},
                        onDirectInstallClick = {},
                        currentRatingId = "pg_13",
                        contentPolicy = shikimoriPolicy,
                    )
                }
            }
        }
        assertNotNull(nodesPg13.findByTag("catalog_max_rating_row"))
        assertNull(nodesPg13.findByTag("catalog_show_hentai_row"))

        val nodesRPlus = collectSemanticsNodes {
            CompositionLocalProvider(LocalDeviceCapabilities provides DeviceCapabilities.defaultAndroidPhone()) {
                ZenithTheme {
                    CatalogProvidersTabContent(
                        providers = emptyList(),
                        selectedId = "shikimori",
                        onSelect = {},
                        currentRatingTitle = "R+",
                        onRatingClick = {},
                        showHentai = false,
                        onToggleShowHentai = {},
                        onNavigateToProviderSettings = {},
                        onRequestUninstall = {},
                        onOpenStore = {},
                        onDirectInstallClick = {},
                        currentRatingId = "r_plus",
                        contentPolicy = shikimoriPolicy,
                    )
                }
            }
        }
        assertNotNull(nodesRPlus.findByTag("catalog_show_hentai_row"))
    }

    @Test
    fun shikimoriScrapingBlocksBothCensorshipControlsWithSwitchToApiButton() {
        val scrapingPolicy = CatalogContentPolicy(
            supportsAgeRating = false,
            ratingTiers = emptyList(),
            supportsAdultToggle = false,
            unsupportedReason = "Unavailable in Scraping mode",
        )

        val nodes = collectSemanticsNodes {
            CompositionLocalProvider(LocalDeviceCapabilities provides DeviceCapabilities.defaultAndroidPhone()) {
                ZenithTheme {
                    CatalogProvidersTabContent(
                        providers = emptyList(),
                        selectedId = "shikimori",
                        onSelect = {},
                        currentRatingTitle = "R+",
                        onRatingClick = {},
                        showHentai = false,
                        onToggleShowHentai = {},
                        onNavigateToProviderSettings = {},
                        onRequestUninstall = {},
                        onOpenStore = {},
                        onDirectInstallClick = {},
                        activeModes = mapOf("shikimori" to "SCRAPING"),
                        currentRatingId = "r_plus",
                        contentPolicy = scrapingPolicy,
                        onSwitchProviderApiMode = {},
                    )
                }
            }
        }

        val ratingRow = nodes.findByTag("catalog_max_rating_row")
        assertNotNull(ratingRow)
        assertTrue(SemanticsProperties.Disabled in ratingRow.config)
        assertNotNull(nodes.findByTag("notice_catalog_censorship_group"))
        assertNotNull(nodes.findByTag("notice_catalog_censorship_group_action"))
    }

    @Test
    fun anilistBlocksAgeRatingAndKeepsAdultToggleEnabled() {
        val anilistPolicy = CatalogContentPolicy(
            supportsAgeRating = false,
            ratingTiers = emptyList(),
            supportsAdultToggle = true,
            unsupportedReason = "AniList supports only 18+ toggle",
        )

        val nodes = collectSemanticsNodes {
            CompositionLocalProvider(LocalDeviceCapabilities provides DeviceCapabilities.defaultAndroidPhone()) {
                ZenithTheme {
                    CatalogProvidersTabContent(
                        providers = emptyList(),
                        selectedId = "anilist",
                        onSelect = {},
                        currentRatingTitle = "R+",
                        onRatingClick = {},
                        showHentai = true,
                        onToggleShowHentai = {},
                        onNavigateToProviderSettings = {},
                        onRequestUninstall = {},
                        onOpenStore = {},
                        onDirectInstallClick = {},
                        currentRatingId = "r_plus",
                        contentPolicy = anilistPolicy,
                    )
                }
            }
        }

        val ratingRow = nodes.findByTag("catalog_max_rating_row")
        assertNotNull(ratingRow)
        assertTrue(SemanticsProperties.Disabled in ratingRow.config)
        assertNotNull(nodes.findByTag("notice_catalog_age_rating"))

        val adultRow = nodes.findByTag("catalog_show_hentai_row")
        assertNotNull(adultRow)
        assertFalse(SemanticsProperties.Disabled in adultRow.config)
    }
}
