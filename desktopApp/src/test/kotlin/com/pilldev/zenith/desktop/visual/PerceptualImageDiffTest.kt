package com.pilldev.zenith.desktop.visual

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PerceptualImageDiffTest {
    @Test
    fun testIdenticalImagesPassWithZeroMismatch() {
        val img1 = createSolidImage(100, 100, Color.DARK_GRAY)
        val img2 = createSolidImage(100, 100, Color.DARK_GRAY)

        val result = PerceptualImageDiff.compare(img1, img2)

        assertTrue(result.passed)
        assertEquals(0.0, result.mismatchRatio)
        assertEquals(0, result.mismatchedPixels)
        assertEquals(10000, result.totalPixels)
        assertEquals(100, result.width)
        assertEquals(100, result.height)
    }

    @Test
    fun testSlightColorDifferenceWithinTolerancePasses() {
        val img1 = createSolidImage(50, 50, Color(100, 100, 100))
        // Subtle shift of 3 per channel: (3 + 3 + 3) / (3 * 255) = 3/255 = ~0.0117 < tolerance 0.05
        val img2 = createSolidImage(50, 50, Color(103, 103, 103))

        val result = PerceptualImageDiff.compare(
            golden = img1,
            actual = img2,
            options = VisualDiffOptions(pixelTolerance = 0.05, maxMismatchRatio = 0.0),
        )

        assertTrue(result.passed)
        assertEquals(0, result.mismatchedPixels)
        assertEquals(0.0, result.mismatchRatio)
    }

    @Test
    fun testColorDifferenceExceedingToleranceFails() {
        val img1 = createSolidImage(50, 50, Color.BLACK)
        val img2 = createSolidImage(50, 50, Color.BLACK)

        // Mutate 5 pixels to white
        for (i in 0 until 5) {
            img2.setRGB(i, 0, Color.WHITE.rgb)
        }

        val result = PerceptualImageDiff.compare(
            golden = img1,
            actual = img2,
            options = VisualDiffOptions(pixelTolerance = 0.05, maxMismatchRatio = 0.0),
        )

        assertFalse(result.passed)
        assertEquals(5, result.mismatchedPixels)
        assertEquals(2500, result.totalPixels)
        assertEquals(5.0 / 2500.0, result.mismatchRatio)
    }

    @Test
    fun testMismatchedDimensionsFailsImmediately() {
        val img1 = createSolidImage(50, 50, Color.BLACK)
        val img2 = createSolidImage(60, 40, Color.BLACK)

        val result = PerceptualImageDiff.compare(img1, img2)

        assertFalse(result.passed)
        assertEquals(1.0, result.mismatchRatio)
        assertTrue(result.details.contains("Dimensions differ"))
    }

    @Test
    fun testDiffMaskGenerationHighlightsChanges() {
        val highlight = 0xFFFF00FF.toInt()
        val img1 = createSolidImage(20, 20, Color.BLUE)
        val img2 = createSolidImage(20, 20, Color.BLUE)

        img2.setRGB(5, 5, Color.RED.rgb)

        val result = PerceptualImageDiff.compare(
            golden = img1,
            actual = img2,
            options = VisualDiffOptions(highlightColorRgb = highlight),
        )

        assertFalse(result.passed)
        assertNotNull(result.diffImage)
        assertEquals(highlight, result.diffImage.getRGB(5, 5))
    }

    @Test
    fun testCompareFilesWritesDiffImageToDisk() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "zenith_diff_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        try {
            val goldenFile = File(tempDir, "golden.png")
            val actualFile = File(tempDir, "actual.png")
            val diffFile = File(tempDir, "diff.png")

            val imgGolden = createSolidImage(30, 30, Color.BLACK)
            val imgActual = createSolidImage(30, 30, Color.WHITE)

            ImageIO.write(imgGolden, "PNG", goldenFile)
            ImageIO.write(imgActual, "PNG", actualFile)

            val result = PerceptualImageDiff.compareFiles(
                goldenFile = goldenFile,
                actualFile = actualFile,
                diffFile = diffFile,
                options = VisualDiffOptions(maxMismatchRatio = 0.0),
            )

            assertFalse(result.passed)
            assertTrue(diffFile.exists())
            assertTrue(diffFile.length() > 0)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testMissingFilesThrowIllegalArgumentException() {
        val missing = File("/path/to/nonexistent/golden.png")
        val dummy = File.createTempFile("zenith_test_", ".png")
        try {
            assertFailsWith<IllegalArgumentException> {
                PerceptualImageDiff.compareFiles(missing, dummy)
            }
        } finally {
            dummy.delete()
        }
    }

    private fun createSolidImage(
        width: Int,
        height: Int,
        color: Color
    ): BufferedImage {
        val img = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        try {
            g.color = color
            g.fillRect(0, 0, width, height)
        } finally {
            g.dispose()
        }
        return img
    }
}
