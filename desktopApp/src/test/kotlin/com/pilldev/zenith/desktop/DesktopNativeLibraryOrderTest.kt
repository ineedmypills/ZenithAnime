package com.pilldev.zenith.desktop

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.desktop.di.create
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skiko.Library
import kotlin.test.Test
import kotlin.test.assertNotNull

/**
 * Synthetic regression test for Linux startup SIGSEGV caused by native libraries
 * loading conflicting C++ ABI symbols before Skiko's libskiko-linux-x64.so.
 */
public class DesktopNativeLibraryOrderTest {
    @Test
    public fun `configureDesktopSystemProperties allows Skiko native calls after DI and SQLite init`() {
        configureDesktopSystemProperties()

        val connection = BundledSQLiteDriver().open(":memory:")
        connection.close()
        DesktopApplicationComponent::class.create()

        Library.load()
        assertNotNull(ColorFilter.makeBlend(0xFF000000.toInt(), BlendMode.SRC_IN))
        assertNotNull(ColorFilter.luma)
    }
}
