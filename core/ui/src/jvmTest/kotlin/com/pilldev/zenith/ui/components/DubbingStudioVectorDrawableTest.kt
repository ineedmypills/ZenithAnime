package com.pilldev.zenith.ui.components

import androidx.compose.ui.graphics.vector.addPathNodes
import kotlinx.coroutines.test.runTest
import zenith.core.ui.generated.resources.Res
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DubbingStudioVectorDrawableTest {
    @Test
    fun studioVectorDrawables_containValidHexColorsAndNoAndroidColorRefs() =
        runTest {
            val drawables =
                listOf(
                    "drawable/no_cover.xml",
                )

            for (path in drawables) {
                val bytes = Res.readBytes(path)
                val xml = bytes.decodeToString()

                assertTrue(xml.contains("<vector"), "Resource $path must be a valid vector drawable")
                assertFalse(
                    xml.contains("@color/"),
                    "Resource $path must NOT contain @color/ references which crash Compose Multiplatform",
                )
                assertFalse(
                    xml.contains("@android:color/"),
                    "Resource $path must NOT contain @android:color/ references",
                )
                assertTrue(
                    xml.contains("fillColor=\"#"),
                    "Resource $path must use valid literal hex colors for fillColor",
                )
            }
        }

    @Test
    fun noCoverVectorDrawable_allPathsParseValidPathNodes() =
        runTest {
            val xml = Res.readBytes("drawable/no_cover.xml").decodeToString()
            val pathDataRegex = Regex("""android:pathData="([^"]+)"""")
            val matches = pathDataRegex.findAll(xml).toList()
            assertEquals(458, matches.size, "no_cover.xml must contain all 458 vector paths")
            for (match in matches) {
                val pathData = match.groupValues.getOrNull(1).orEmpty()
                val nodes = addPathNodes(pathData)
                assertTrue(nodes.isNotEmpty(), "Path nodes must not be empty for pathData: $pathData")
            }
        }
}
