package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.domain.repository.FeedbackSettingsRepository
import kotlin.time.Clock

public class FeedbackSettingsRepositoryImpl(
    private val store: PreferencesStore,
) : FeedbackSettingsRepository {
    override fun isFeedbackDisabled(): Boolean = store.preferences.value.feedback.isFeedbackDisabled

    override fun setFeedbackDisabled(disabled: Boolean) {
        store.updatePreferences { it.copy(feedback = it.feedback.copy(isFeedbackDisabled = disabled)) }
    }

    override fun isFeedbackPostponed(): Boolean {
        val now = Clock.System.now().toEpochMilliseconds()
        return now < store.preferences.value.feedback.feedbackPostponedUntilEpochMs
    }

    override fun postponeFeedback(days: Int) {
        val now = Clock.System.now().toEpochMilliseconds()
        val postponedUntil = now + (days * 86_400_000L)
        store.updatePreferences { it.copy(feedback = it.feedback.copy(feedbackPostponedUntilEpochMs = postponedUntil)) }
    }

    override fun shouldShowDopamineFeedback(): Boolean {
        if (isFeedbackDisabled()) return false
        if (isFeedbackPostponed()) return false
        val episodes = store.preferences.value.feedback.episodesWatchedCount
        val bookmarks = store.preferences.value.feedback.bookmarksAddedCount
        return episodes >= 3 || bookmarks >= 3
    }

    override fun recordEpisodeCompleted(): Int {
        val newCount = store.preferences.value.feedback.episodesWatchedCount + 1
        store.updatePreferences { it.copy(feedback = it.feedback.copy(episodesWatchedCount = newCount)) }
        return newCount
    }

    override fun recordBookmarkAdded(): Int {
        val newCount = store.preferences.value.feedback.bookmarksAddedCount + 1
        store.updatePreferences { it.copy(feedback = it.feedback.copy(bookmarksAddedCount = newCount)) }
        return newCount
    }

    override fun recordFeedbackPromptDismissed() {
        postponeFeedback(14)
    }
}
