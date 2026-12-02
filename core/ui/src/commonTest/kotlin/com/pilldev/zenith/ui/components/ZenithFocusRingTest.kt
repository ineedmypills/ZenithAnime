package com.pilldev.zenith.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import kotlin.test.Test
import kotlin.test.assertTrue

class ZenithFocusRingTest {
    @Test
    fun whenEnabled_modifierAddsFocusDecoration() {
        val base = Modifier
        val modifier = base.zenithFocusRing(shape = CircleShape, enabled = true)
        assertTrue(base !== modifier)
    }

    @Test
    fun whenDisabled_modifierReturnsUnmodifiedChainWithoutFocusable() {
        val base = Modifier
        val modifier = base.zenithFocusRing(shape = CircleShape, enabled = false)
        assertTrue(base === modifier)
    }

    @Test
    fun whenCustomInteractionSourceProvided_modifierAcceptsSharedSourceAndFocusableFlag() {
        val interactionSource = MutableInteractionSource()
        val base = Modifier
        val modifier =
            base.zenithFocusRing(
                shape = CircleShape,
                interactionSource = interactionSource,
                enabled = true,
                focusable = false,
            )
        assertTrue(base !== modifier)
    }
}
