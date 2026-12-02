package com.pilldev.zenith.feature.player.session

import com.pilldev.zenith.feature.player.player.FakeZenithPlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerMediaSessionControllerTest {
    private class RecordingPlatformSession : PlatformMediaSession {
        var activated = false
        var deactivated = false
        var commandCallback: ((MediaSessionCommand) -> Unit)? = null
        val metadataUpdates = mutableListOf<MediaSessionMetadata?>()
        val stateUpdates = mutableListOf<MediaSessionPlaybackState>()

        override fun activate(onCommand: (MediaSessionCommand) -> Unit) {
            activated = true
            commandCallback = onCommand
        }

        override fun updateMetadata(metadata: MediaSessionMetadata?) {
            metadataUpdates += metadata
        }

        override fun updatePlaybackState(state: MediaSessionPlaybackState) {
            stateUpdates += state
        }

        override fun deactivate() {
            deactivated = true
        }
    }

    @Test
    fun controller_publishesMetadataState_andRoutesCommands() {
        val dispatcher = StandardTestDispatcher()
        val scope = TestScope(dispatcher)
        val player = FakeZenithPlayer()
        val session = RecordingPlatformSession()
        val selectedEpisodes = mutableListOf<Int>()

        val controller =
            PlayerMediaSessionController(
                player = player,
                platformSession = session,
                scope = scope,
                onSelectEpisode = { selectedEpisodes += it },
            )

        controller.start()
        assertTrue(session.activated)

        controller.updateEpisodeContext(
            animeId = 42,
            title = "Bocchi the Rock!",
            subtitle = "Episode 3 • ProviderC",
            episodeNumber = 3,
            canGoPrevious = true,
            canGoNext = true,
        )
        player.mutableDuration.value = 1_440_000L
        player.mutableIsPlaying.value = true
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, session.metadataUpdates.size)
        assertEquals("Bocchi the Rock!", session.metadataUpdates.last()?.title)
        assertTrue(session.stateUpdates.last().isPlaying)
        assertTrue(session.stateUpdates.last().canGoPrevious)
        assertTrue(session.stateUpdates.last().canGoNext)

        session.commandCallback?.invoke(MediaSessionCommand.Pause)
        assertFalse(player.isPlaying.value)

        session.commandCallback?.invoke(MediaSessionCommand.TogglePlayPause)
        assertTrue(player.isPlaying.value)

        session.commandCallback?.invoke(MediaSessionCommand.SeekTo(60_000L))
        assertEquals(60_000L, player.currentPosition.value)

        session.commandCallback?.invoke(MediaSessionCommand.SeekBy(10_000L))
        assertEquals(70_000L, player.currentPosition.value)

        session.commandCallback?.invoke(MediaSessionCommand.PreviousEpisode)
        session.commandCallback?.invoke(MediaSessionCommand.NextEpisode)
        assertEquals(listOf(2, 4), selectedEpisodes)

        session.commandCallback?.invoke(MediaSessionCommand.Stop)
        assertEquals(1, player.stopCount)

        controller.close()
        assertTrue(session.deactivated)
    }
}
