package com.pilldev.zenith.data.sync

import com.pilldev.zenith.domain.model.SyncAppSettings
import com.pilldev.zenith.domain.model.SyncBookmarkItem
import com.pilldev.zenith.domain.model.SyncExtensionState
import com.pilldev.zenith.domain.model.SyncHistoryItem
import com.pilldev.zenith.domain.model.SyncLibrary
import com.pilldev.zenith.domain.model.SyncProviderPackage
import com.pilldev.zenith.domain.model.WatchHistoryDto
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncBundleMergerTest {
    @Test
    fun merge_bookmarks_latestTimestampWinsAndCombinesDisjointSets() {
        val local = ZenithSyncBundle(
            timestamp = 1000L,
            library = SyncLibrary(
                bookmarks = listOf(
                    SyncBookmarkItem(mediaId = "1", status = "watching", animeJson = "{}", updatedAt = 2000L),
                    SyncBookmarkItem(mediaId = "2", status = "plan_to_watch", animeJson = "{}", updatedAt = 1000L),
                ),
            ),
        )

        val remote = ZenithSyncBundle(
            timestamp = 2000L,
            library = SyncLibrary(
                bookmarks = listOf(
                    SyncBookmarkItem(mediaId = "2", status = "completed", animeJson = "{}", updatedAt = 3000L),
                    SyncBookmarkItem(mediaId = "3", status = "dropped", animeJson = "{}", updatedAt = 1500L),
                ),
            ),
        )

        val merged = SyncBundleMerger.merge(local, remote)

        assertEquals(3, merged.library.bookmarks.size)
        val bm1 = merged.library.bookmarks.find { it.mediaId == "1" }
        val bm2 = merged.library.bookmarks.find { it.mediaId == "2" }
        val bm3 = merged.library.bookmarks.find { it.mediaId == "3" }

        assertEquals("watching", bm1?.status)
        assertEquals("completed", bm2?.status)
        assertEquals(3000L, bm2?.updatedAt)
        assertEquals("dropped", bm3?.status)
    }

    @Test
    fun merge_history_preservesCompletionAndMaxPositionAndLatestTimestamp() {
        val local = ZenithSyncBundle(
            timestamp = 1000L,
            history = listOf(
                SyncHistoryItem(mediaId = "10", episodeNumber = 1, position = 120_000L, duration = 1400_000L, timestamp = 1000L, isCompleted = false),
                SyncHistoryItem(mediaId = "10", episodeNumber = 2, position = 500_000L, duration = 1400_000L, timestamp = 3000L, isCompleted = false),
            ),
        )

        val remote = ZenithSyncBundle(
            timestamp = 2000L,
            history = listOf(
                SyncHistoryItem(mediaId = "10", episodeNumber = 1, position = 600_000L, duration = 1400_000L, timestamp = 2000L, isCompleted = true),
                SyncHistoryItem(mediaId = "10", episodeNumber = 2, position = 200_000L, duration = 1400_000L, timestamp = 1000L, isCompleted = false),
            ),
        )

        val merged = SyncBundleMerger.merge(local, remote)

        val ep1 = merged.history.find { it.episodeNumber == 1 }
        val ep2 = merged.history.find { it.episodeNumber == 2 }

        assertEquals(600_000L, ep1?.position)
        assertTrue(ep1?.isCompleted == true)
        assertEquals(2000L, ep1?.timestamp)

        assertEquals(500_000L, ep2?.position)
        assertTrue(ep2?.isCompleted == false)
        assertEquals(3000L, ep2?.timestamp)
    }

    @Test
    fun merge_customLists_unionsAndDeduplicatesItems() {
        val local = ZenithSyncBundle(
            timestamp = 1000L,
            library = SyncLibrary(
                customLists = mapOf(
                    "favorites" to listOf("100", "200"),
                ),
            ),
        )

        val remote = ZenithSyncBundle(
            timestamp = 2000L,
            library = SyncLibrary(
                customLists = mapOf(
                    "favorites" to listOf("200", "300"),
                    "shounen" to listOf("400"),
                ),
            ),
        )

        val merged = SyncBundleMerger.merge(local, remote)

        assertEquals(listOf("100", "200", "300"), merged.library.customLists["favorites"])
        assertEquals(listOf("400"), merged.library.customLists["shounen"])
    }

    @Test
    fun merge_appSettings_newerUpdatedAtWins() {
        val olderSettings = SyncAppSettings(themeMode = "light", updatedAt = 1000L)
        val newerSettings = SyncAppSettings(themeMode = "dark", updatedAt = 2000L)

        val bundleOlder = ZenithSyncBundle(timestamp = 1000L, appSettings = olderSettings)
        val bundleNewer = ZenithSyncBundle(timestamp = 2000L, appSettings = newerSettings)

        val merged1 = SyncBundleMerger.merge(bundleOlder, bundleNewer)
        assertEquals("dark", merged1.appSettings.themeMode)

        val merged2 = SyncBundleMerger.merge(bundleNewer, bundleOlder)
        assertEquals("dark", merged2.appSettings.themeMode)
    }

    @Test
    fun merge_extensionRepositoriesAndState_unionsAndMergesSettings() {
        val local = ZenithSyncBundle(
            timestamp = 1000L,
            extensionRepositories = listOf("https://repo1.org", "https://repo2.org"),
            extensionState = SyncExtensionState(
                activeProviders = listOf("provider_a"),
                providerSettings = mapOf(
                    "provider_a" to mapOf("token" to "local_token", "quality" to "720"),
                ),
            ),
        )

        val remote = ZenithSyncBundle(
            timestamp = 2000L,
            extensionRepositories = listOf("https://repo2.org", "https://repo3.org"),
            extensionState = SyncExtensionState(
                activeProviders = listOf("provider_a", "provider_c"),
                providerSettings = mapOf(
                    "provider_a" to mapOf("quality" to "1080"),
                    "provider_c" to mapOf("domain" to "official"),
                ),
            ),
        )

        val merged = SyncBundleMerger.merge(local, remote)

        assertEquals(listOf("https://repo1.org", "https://repo2.org", "https://repo3.org"), merged.extensionRepositories)
        assertEquals(listOf("provider_a", "provider_c"), merged.extensionState.activeProviders)

        val providerASettings = merged.extensionState.providerSettings["provider_a"]
        assertEquals("local_token", providerASettings?.get("token"))
        assertEquals("1080", providerASettings?.get("quality"))

        val providerCSettings = merged.extensionState.providerSettings["provider_c"]
        assertEquals("official", providerCSettings?.get("domain"))
    }

    @Test
    fun merge_providerPackages_keepsNewestPackagePerProviderId() {
        val older = SyncProviderPackage(
            providerId = "community-provider",
            sha256 = "old",
            modifiedAtMillis = 1L,
            payloadBase64 = "b2xk",
        )
        val newer = SyncProviderPackage(
            providerId = "community-provider",
            sha256 = "new",
            modifiedAtMillis = 2L,
            payloadBase64 = "bmV3",
        )
        val other = SyncProviderPackage(
            providerId = "other-provider",
            sha256 = "other",
            modifiedAtMillis = 1L,
            payloadBase64 = "b3RoZXI=",
        )

        val merged = SyncBundleMerger.merge(
            local = ZenithSyncBundle(
                timestamp = 1L,
                extensionState = SyncExtensionState(providerPackages = listOf(older, other)),
            ),
            remote = ZenithSyncBundle(
                timestamp = 2L,
                extensionState = SyncExtensionState(providerPackages = listOf(newer)),
            ),
        )

        assertEquals(setOf(newer, other), merged.extensionState.providerPackages.toSet())
    }

    @Test
    fun mergeWatchHistory_granularlyMergesWatchHistoryDto() {
        val local = listOf(
            WatchHistoryDto(animeId = 54856, episodeNumber = 1, position = 100L, duration = 1000L, timestamp = 1000L),
            WatchHistoryDto(animeId = 54856, episodeNumber = 2, position = 300L, duration = 1000L, timestamp = 5000L),
        )
        val remote = listOf(
            WatchHistoryDto(animeId = 54856, episodeNumber = 1, position = 500L, duration = 1000L, timestamp = 2000L),
            WatchHistoryDto(animeId = 54856, episodeNumber = 2, position = 150L, duration = 1000L, timestamp = 2000L),
        )

        val merged = SyncBundleMerger.mergeWatchHistory(local, remote)
        val ep1 = merged.find { it.episodeNumber == 1 }
        val ep2 = merged.find { it.episodeNumber == 2 }

        assertEquals(500L, ep1?.position)
        assertEquals(300L, ep2?.position)
    }
}
