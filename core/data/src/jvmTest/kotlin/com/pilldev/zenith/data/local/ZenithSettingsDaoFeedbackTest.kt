package com.pilldev.zenith.data.local

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ZenithSettingsDaoFeedbackTest {
    private lateinit var database: ZenithDatabase
    private lateinit var dao: ZenithSettingsDao

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        dao = database.settingsDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun initialFeedbackState_notDisabled_notPostponed_shouldNotShowInitially() {
        assertFalse(dao.isFeedbackDisabled())
        assertFalse(dao.isFeedbackPostponed())
        assertEquals(0, dao.getEpisodesWatchedCount())
        assertEquals(0, dao.getBookmarksAddedCount())
        assertFalse(dao.shouldShowDopamineFeedback())
    }

    @Test
    fun reachingEpisodesThreshold_triggersDopamineFeedback() {
        dao.recordEpisodeCompleted()
        assertEquals(1, dao.getEpisodesWatchedCount())
        assertFalse(dao.shouldShowDopamineFeedback())

        dao.recordEpisodeCompleted()
        assertEquals(2, dao.getEpisodesWatchedCount())
        assertFalse(dao.shouldShowDopamineFeedback())

        dao.recordEpisodeCompleted()
        assertEquals(3, dao.getEpisodesWatchedCount())
        assertTrue(dao.shouldShowDopamineFeedback())
    }

    @Test
    fun reachingBookmarksThreshold_triggersDopamineFeedback() {
        dao.recordBookmarkAdded()
        assertEquals(1, dao.getBookmarksAddedCount())
        assertFalse(dao.shouldShowDopamineFeedback())

        dao.recordBookmarkAdded()
        dao.recordBookmarkAdded()
        assertEquals(3, dao.getBookmarksAddedCount())
        assertTrue(dao.shouldShowDopamineFeedback())
    }

    @Test
    fun feedbackDisabled_suppressesDopamineFeedback() {
        repeat(5) { dao.recordEpisodeCompleted() }
        assertTrue(dao.shouldShowDopamineFeedback())

        dao.setFeedbackDisabled(true)
        assertTrue(dao.isFeedbackDisabled())
        assertFalse(dao.shouldShowDopamineFeedback())
    }

    @Test
    fun feedbackPostponed_suppressesDopamineFeedback() {
        repeat(5) { dao.recordBookmarkAdded() }
        assertTrue(dao.shouldShowDopamineFeedback())

        dao.postponeFeedback(14)
        assertTrue(dao.isFeedbackPostponed())
        assertFalse(dao.shouldShowDopamineFeedback())
    }

    @Test
    fun recordFeedbackPromptDismissed_postponesFeedback() {
        repeat(5) { dao.recordEpisodeCompleted() }
        assertTrue(dao.shouldShowDopamineFeedback())

        dao.recordFeedbackPromptDismissed()
        assertTrue(dao.isFeedbackPostponed())
        assertFalse(dao.shouldShowDopamineFeedback())
    }
}
