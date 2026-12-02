package com.pilldev.zenith.ui.components

import kotlin.test.Test
import kotlin.test.assertNull

class DubbingStudioLogoTest {
    @Test
    fun studioDrawableRes_returnsNullForGenericMonogramRendering() {
        assertNull(studioDrawableRes("subtitles"))
        assertNull(studioDrawableRes("unknown_studio"))
    }
}
