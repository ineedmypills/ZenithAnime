package com.pilldev.zenith.feature.player.ui

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.feature.player.component.PlayerComponent
import com.pilldev.zenith.feature.player.model.SelectionMode
import com.pilldev.zenith.feature.player.store.PlayerStore
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayerKeyEventsTest {
    private class TestPlayerComponent : PlayerComponent {
        var lastIntent: PlayerStore.Intent? = null
        override val models get() = throw UnsupportedOperationException()
        override val labels get() = throw UnsupportedOperationException()
        override val player get() = throw UnsupportedOperationException()
        override val playerSettingsManager get() = throw UnsupportedOperationException()
        override val settingsDialogSlot get() = throw UnsupportedOperationException()
        override val episodeDialogSlot get() = throw UnsupportedOperationException()

        override fun onOpenSettingsDialog() {}

        override fun onDismissSettingsDialog() {}

        override fun onOpenEpisodeDialog() {}

        override fun onDismissEpisodeDialog() {}

        override fun onIntent(intent: PlayerStore.Intent) {
            lastIntent = intent
        }
    }

    @Test
    fun testSpacebarAndMediaPlayPauseTogglesPlay() {
        val component = TestPlayerComponent()
        var toggledPlay = false
        var shownControls: Boolean? = null

        val handled = handlePlayerKey(
            key = Key.Spacebar,
            isPlaying = false,
            showControls = false,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = { toggledPlay = true },
            onTriggerSeek = {},
            onShowControlsChange = { shownControls = it },
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handled)
        assertTrue(toggledPlay)
        assertEquals(true, shownControls)
    }

    @Test
    fun testDirectionCenterTogglesControlsWhenHiddenAndPlaysWhenShown() {
        val component = TestPlayerComponent()
        var toggledPlay = false
        var shownControls: Boolean? = null

        // 1. Controls are hidden: pressing Center shows controls
        val handledHidden = handlePlayerKey(
            key = Key.DirectionCenter,
            isPlaying = true,
            showControls = false,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = { toggledPlay = true },
            onTriggerSeek = {},
            onShowControlsChange = { shownControls = it },
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledHidden)
        assertEquals(true, shownControls)
        assertFalse(toggledPlay)

        // 2. Controls are shown: pressing Center toggles play
        val handledShown = handlePlayerKey(
            key = Key.DirectionCenter,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = { toggledPlay = true },
            onTriggerSeek = {},
            onShowControlsChange = { shownControls = it },
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledShown)
        assertTrue(toggledPlay)

        // 3. SelectionMode active (e.g. Episodes or Quality open): Center passes through to panel items
        toggledPlay = false
        val handledInSelectionMode = handlePlayerKey(
            key = Key.DirectionCenter,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.EPISODES,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = { toggledPlay = true },
            onTriggerSeek = {},
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertFalse(handledInSelectionMode)
        assertFalse(toggledPlay)
    }

    @Test
    fun testDirectionUpDownShowsControlsWhenHiddenAndPassesThroughWhenShown() {
        val component = TestPlayerComponent()
        var shownControls: Boolean? = null

        // Hidden: shows controls
        val handledHidden = handlePlayerKey(
            key = Key.DirectionUp,
            isPlaying = true,
            showControls = false,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = { shownControls = it },
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledHidden)
        assertEquals(true, shownControls)

        // Shown: returns false so D-Pad can navigate focus between top/bottom controls
        val handledShown = handlePlayerKey(
            key = Key.DirectionUp,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertFalse(handledShown)
    }

    @Test
    fun testDirectionLeftRightSeeksWhenHiddenAndPassesThroughWhenShown() {
        val component = TestPlayerComponent()
        var seekForward: Boolean? = null
        var shownControls: Boolean? = null

        // 1. Controls are hidden: DirectionLeft seeks backward and shows controls
        val handledLeftHidden = handlePlayerKey(
            key = Key.DirectionLeft,
            isPlaying = true,
            showControls = false,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = { seekForward = it },
            onShowControlsChange = { shownControls = it },
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledLeftHidden)
        assertEquals(false, seekForward)
        assertEquals(true, shownControls)

        // 2. Controls are hidden: DirectionRight seeks forward and shows controls
        seekForward = null
        shownControls = null
        val handledRightHidden = handlePlayerKey(
            key = Key.DirectionRight,
            isPlaying = true,
            showControls = false,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = { seekForward = it },
            onShowControlsChange = { shownControls = it },
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledRightHidden)
        assertEquals(true, seekForward)
        assertEquals(true, shownControls)

        // 3. Controls are shown: DirectionLeft and DirectionRight return false so D-pad focus navigates buttons
        seekForward = null
        val handledLeftShown = handlePlayerKey(
            key = Key.DirectionLeft,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = { seekForward = it },
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertFalse(handledLeftShown)
        assertEquals(null, seekForward)

        val handledRightShown = handlePlayerKey(
            key = Key.DirectionRight,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = { seekForward = it },
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertFalse(handledRightShown)
        assertEquals(null, seekForward)

        // 4. Dedicated media keys (MediaRewind / MediaFastForward) always seek regardless of showControls
        val handledRewind = handlePlayerKey(
            key = Key.MediaRewind,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = { seekForward = it },
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledRewind)
        assertEquals(false, seekForward)
    }

    @Test
    fun testEscapeOrBackDismissesSheetThenControlsThenNavigatesBack() {
        val component = TestPlayerComponent()
        var dismissedMode: SelectionMode? = null
        var hiddenControls: Boolean? = null
        var navigatedBack = false

        // 1. SelectionMode open -> closes selection mode
        handlePlayerKey(
            key = Key.Escape,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.EPISODES,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = {},
            onSelectionModeChange = { dismissedMode = it },
            onBack = { navigatedBack = true },
        )
        assertEquals(SelectionMode.NONE, dismissedMode)
        assertFalse(navigatedBack)

        // 2. Controls visible -> hides controls
        handlePlayerKey(
            key = Key.Escape,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = { hiddenControls = it },
            onSelectionModeChange = {},
            onBack = { navigatedBack = true },
        )
        assertEquals(false, hiddenControls)
        assertFalse(navigatedBack)

        // 3. Controls hidden -> navigates back
        handlePlayerKey(
            key = Key.Escape,
            isPlaying = true,
            showControls = false,
            selectionMode = SelectionMode.NONE,
            state = PlayerStore.State(),
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = { navigatedBack = true },
        )
        assertTrue(navigatedBack)
    }

    @Test
    fun testMediaNextAndPreviousEpisodeHandling() {
        val component = TestPlayerComponent()
        val episodes = persistentListOf(
            EpisodeSource(number = 1),
            EpisodeSource(number = 2),
        )
        val state = PlayerStore.State(
            currentEpisodeNumber = 1,
            episodes = episodes,
            totalEpisodes = 2,
        )

        // MediaNext from episode 1
        val handledNext = handlePlayerKey(
            key = Key.MediaNext,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = state,
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertTrue(handledNext)
        assertEquals(PlayerStore.Intent.SelectEpisode(2), component.lastIntent)

        // MediaPrevious from episode 1 is out of bounds (returns false)
        val handledPrev = handlePlayerKey(
            key = Key.MediaPrevious,
            isPlaying = true,
            showControls = true,
            selectionMode = SelectionMode.NONE,
            state = state,
            component = component,
            onTogglePlay = {},
            onTriggerSeek = {},
            onShowControlsChange = {},
            onSelectionModeChange = {},
            onBack = {},
        )
        assertFalse(handledPrev)
    }

    @Test
    fun testDirectionCenterAndEnterDoNotSwallowClickWhenHudControlHasFocus() {
        val component = TestPlayerComponent()
        var toggledPlay = false

        for (key in listOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)) {
            val handled = handlePlayerKey(
                key = key,
                isPlaying = true,
                showControls = true,
                selectionMode = SelectionMode.NONE,
                state = PlayerStore.State(),
                component = component,
                onTogglePlay = { toggledPlay = true },
                onTriggerSeek = {},
                onShowControlsChange = {},
                onSelectionModeChange = {},
                onBack = {},
                hasFocusedControl = true,
            )
            assertFalse(handled, "Expected $key to pass through when a HUD button holds focus")
            assertFalse(toggledPlay)
        }
    }

    @Test
    fun testAllDpadDirectionsRestoreHudWhenHiddenAndPassThroughWhenVisible() {
        val component = TestPlayerComponent()

        for (key in listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)) {
            var restored = false
            val handledHidden = handlePlayerKey(
                key = key,
                isPlaying = true,
                showControls = false,
                selectionMode = SelectionMode.NONE,
                state = PlayerStore.State(),
                component = component,
                onTogglePlay = {},
                onTriggerSeek = {},
                onShowControlsChange = { restored = it },
                onSelectionModeChange = {},
                onBack = {},
                hasFocusedControl = false,
            )
            assertTrue(handledHidden, "Expected $key to restore HUD when hidden")
            assertTrue(restored, "Expected $key to set showControls=true")

            val handledVisible = handlePlayerKey(
                key = key,
                isPlaying = true,
                showControls = true,
                selectionMode = SelectionMode.NONE,
                state = PlayerStore.State(),
                component = component,
                onTogglePlay = {},
                onTriggerSeek = {},
                onShowControlsChange = {},
                onSelectionModeChange = {},
                onBack = {},
                hasFocusedControl = true,
            )
            assertFalse(handledVisible, "Expected $key to pass through for 2D D-Pad focus traversal when HUD is visible")
        }
    }

    @Test
    fun testPlayerHudFocusRequestersProvidesDistinctTargetsAcrossZones() {
        val masterPlay = FocusRequester()
        val requesters = PlayerHudFocusRequesters(playPause = masterPlay)
        val allRequesters = setOf(
            requesters.playPause,
            requesters.back,
            requesters.episodes,
            requesters.speed,
            requesters.aspect,
            requesters.lock,
            requesters.audio,
            requesters.settings,
            requesters.prev,
            requesters.rewind,
            requesters.forward,
            requesters.next,
            requesters.seekBar,
            requesters.manualSkip,
            requesters.unlock,
        )
        assertEquals(masterPlay, requesters.playPause)
        assertEquals(15, allRequesters.size)
    }
}
