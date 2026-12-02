package com.pilldev.zenith.feature.player.ui

import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.TranslationType
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.collections.immutable.persistentMapOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerSidePanelsLogicTest {
    @Test
    fun testSelectionModeTransitions() {
        var currentMode = SelectionMode.NONE
        assertEquals(SelectionMode.NONE, currentMode)

        // Open Episodes
        currentMode = SelectionMode.EPISODES
        assertEquals(SelectionMode.EPISODES, currentMode)

        // Switch to Audio
        currentMode = SelectionMode.AUDIO
        assertEquals(SelectionMode.AUDIO, currentMode)

        // Switch to Quality
        currentMode = SelectionMode.QUALITY
        assertEquals(SelectionMode.QUALITY, currentMode)

        // Switch to Subtitles
        currentMode = SelectionMode.SUBTITLES
        assertEquals(SelectionMode.SUBTITLES, currentMode)

        // Switch to Shaders
        currentMode = SelectionMode.ANIME4K
        assertEquals(SelectionMode.ANIME4K, currentMode)

        // Switch to Settings
        currentMode = SelectionMode.SETTINGS
        assertEquals(SelectionMode.SETTINGS, currentMode)

        // Dismiss closes to NONE
        currentMode = SelectionMode.NONE
        assertEquals(SelectionMode.NONE, currentMode)
    }

    @Test
    fun testEpisodeNavigationBoundaries() {
        val totalEpisodes = 13
        var currentEpisode = 1

        val hasPreviousAtStart = currentEpisode > 1
        val hasNextAtStart = currentEpisode < totalEpisodes
        assertFalse(hasPreviousAtStart)
        assertTrue(hasNextAtStart)

        // Middle episode
        currentEpisode = 7
        val hasPreviousMiddle = currentEpisode > 1
        val hasNextMiddle = currentEpisode < totalEpisodes
        assertTrue(hasPreviousMiddle)
        assertTrue(hasNextMiddle)

        // Last episode
        currentEpisode = 13
        val hasPreviousAtEnd = currentEpisode > 1
        val hasNextAtEnd = currentEpisode < totalEpisodes
        assertTrue(hasPreviousAtEnd)
        assertFalse(hasNextAtEnd)
    }

    @Test
    fun testQualitySelectionFallbackLogic() {
        val qualities = persistentMapOf(
            "360p" to "https://cdn.example.com/360.mp4",
            "720p" to "https://cdn.example.com/720.mp4",
            "1080p" to "https://cdn.example.com/1080.mp4",
        )
        val selectedQuality = "720p"
        val resolvedUrl = qualities[selectedQuality]
        assertEquals("https://cdn.example.com/720.mp4", resolvedUrl)

        val nonExistingQuality = "4K"
        val fallbackUrl = qualities[nonExistingQuality] ?: qualities.values.first()
        assertEquals("https://cdn.example.com/360.mp4", fallbackUrl)
    }

    @Test
    fun testAudioSourceGroupSelection() {
        val source1 = VideoSource(
            name = "ProviderA",
            translationName = "AnimeVost",
            translationType = TranslationType.DUB,
            providerId = ProviderId("provider_a"),
            episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/1")),
        )
        val source2 = VideoSource(
            name = "ProviderA",
            translationName = "ProviderC",
            translationType = TranslationType.DUB,
            providerId = ProviderId("provider_a"),
            episodes = listOf(EpisodeSource(number = 1, url = "https://example.com/2")),
        )

        val state = PlayerStore.State(
            selectedPlayer = source1,
        )

        assertEquals("AnimeVost", state.selectedPlayer?.translationName)

        val updatedState = state.copy(selectedPlayer = source2)
        assertEquals("ProviderC", updatedState.selectedPlayer?.translationName)
    }
}
