package com.pilldev.zenith.feature.bookmarks.ui

import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BookmarksHeaderCountsTest {
    @Test
    fun computeBookmarkTabCounts_handlesEmptyAndGroupedStatuses() {
        assertEquals(mapOf("all" to 0), computeBookmarkTabCounts(emptyList()))

        val items =
            listOf(
                BookmarkItem(anime = CanonicalAnimeFixtures.HORIMIYA, status = "watching"),
                BookmarkItem(anime = CanonicalAnimeFixtures.HORIMIYA.copy(id = 2), status = "watching"),
                BookmarkItem(anime = CanonicalAnimeFixtures.HORIMIYA.copy(id = 3), status = "completed"),
                BookmarkItem(anime = CanonicalAnimeFixtures.HORIMIYA.copy(id = 4), status = "planned"),
            )
        val counts = computeBookmarkTabCounts(items)
        assertEquals(4, counts["all"])
        assertEquals(2, counts["watching"])
        assertEquals(1, counts["completed"])
        assertEquals(1, counts["planned"])
        assertNull(counts["dropped"])
    }

    @Test
    fun bookmarksGridMinSize_adaptsByWidthSizeClass() {
        assertEquals(156.dp, bookmarksGridMinSize(ZenithWidthSizeClass.Compact))
        assertEquals(172.dp, bookmarksGridMinSize(ZenithWidthSizeClass.Medium))
        assertEquals(184.dp, bookmarksGridMinSize(ZenithWidthSizeClass.Expanded))
        assertEquals(200.dp, bookmarksGridMinSize(ZenithWidthSizeClass.Large))
        assertEquals(200.dp, bookmarksGridMinSize(ZenithWidthSizeClass.ExtraLarge))
    }
}
