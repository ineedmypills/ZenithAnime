package com.pilldev.zenith

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertTrue
import com.pilldev.zenith.domain.model.AppOptionId
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OptionCompatibilityArchitectureTest {
    @Test
    fun `option compatibility validator references every AppOptionId`() {
        val validatorFile =
            Konsist
                .scopeFromProject()
                .files
                .first { it.name == "OptionCompatibilityValidator" }
        val text = validatorFile.text
        AppOptionId.entries.forEach { optionId ->
            assertTrue(
                text.contains("AppOptionId.${optionId.name}"),
                "OptionCompatibilityValidator must handle AppOptionId.${optionId.name}",
            )
        }
    }

    @Test
    fun `compatibility files avoid reflection, util packages, and em dashes`() {
        val compatFiles =
            Konsist
                .scopeFromProject()
                .files
                .filter {
                    !it.path.contains("/test/") &&
                        !it.path.contains("/jvmTest/") &&
                        (
                            it.name.contains("OptionCompatibility") ||
                                it.name.contains("DeviceCapabilities") ||
                                it.name.contains("DesktopAccentColorProber")
                        )
                }

        assertTrue(compatFiles.isNotEmpty(), "Expected compatibility files to exist")

        compatFiles.assertTrue { file ->
            val pkg = file.packagee?.name.orEmpty()
            !pkg.contains(".util") &&
                !pkg.contains(".utils") &&
                !file.text.contains("java.lang.reflect") &&
                !file.text.contains("kotlin.reflect") &&
                !file.text.contains("Class.forName") &&
                !file.text.contains("\u2014")
        }
    }

    @Test
    fun `dead appearance controls remain removed from UI`() {
        val appearanceFiles =
            Konsist
                .scopeFromProject()
                .files
                .filter {
                    it.name == "AppearanceCategory" || it.name == "AppearanceCategorySubViews"
                }

        assertTrue(appearanceFiles.size == 2)
        appearanceFiles.forEach { file ->
            assertFalse(
                file.text.contains("setting_dynamic_icon"),
                "${file.name} must not render removed setting_dynamic_icon",
            )
            assertFalse(
                file.text.contains("setting_blur_details"),
                "${file.name} must not render removed setting_blur_details",
            )
        }
    }
}
