package com.pilldev.zenith.desktop.visual

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

/**
 * Deterministic perceptual image difference calculator for visual regression verification.
 * Compares two images pixel-by-pixel with color distance tolerance, generating highlighted diff masks.
 */
public object PerceptualImageDiff {
    public fun compare(
        golden: BufferedImage,
        actual: BufferedImage,
        options: VisualDiffOptions = VisualDiffOptions(),
    ): VisualDiffResult {
        if (golden.width != actual.width || golden.height != actual.height) return dimensionMismatch(golden, actual)

        val width = golden.width
        val height = golden.height
        val totalPixels = width * height
        val (diffImage, mismatchedPixels) = createDiffImage(golden, actual, options)
        val mismatchRatio = if (totalPixels > 0) mismatchedPixels.toDouble() / totalPixels.toDouble() else 0.0
        val passed = mismatchRatio <= options.maxMismatchRatio

        return VisualDiffResult(
            passed = passed,
            mismatchRatio = mismatchRatio,
            mismatchedPixels = mismatchedPixels,
            totalPixels = totalPixels,
            width = width,
            height = height,
            diffImage = diffImage,
            details = comparisonDetails(passed, mismatchRatio, mismatchedPixels, totalPixels),
        )
    }

    private fun dimensionMismatch(
        golden: BufferedImage,
        actual: BufferedImage,
    ): VisualDiffResult {
        val total = (golden.width * golden.height).coerceAtLeast(actual.width * actual.height)
        return VisualDiffResult(
            passed = false,
            mismatchRatio = 1.0,
            mismatchedPixels = total,
            totalPixels = total,
            width = actual.width,
            height = actual.height,
            details = "Dimensions differ: Golden is ${golden.width}x${golden.height}, Actual is ${actual.width}x${actual.height}",
        )
    }

    private fun createDiffImage(
        golden: BufferedImage,
        actual: BufferedImage,
        options: VisualDiffOptions,
    ): Pair<BufferedImage, Int> {
        val diffImage = BufferedImage(golden.width, golden.height, BufferedImage.TYPE_INT_ARGB)
        var mismatchedPixels = 0
        for (y in 0 until golden.height) {
            for (x in 0 until golden.width) {
                val actualPixel = actual.getRGB(x, y)
                if (pixelMismatch(golden.getRGB(x, y), actualPixel, options.pixelTolerance)) {
                    mismatchedPixels++
                    diffImage.setRGB(x, y, options.highlightColorRgb)
                } else {
                    diffImage.setRGB(x, y, dimmedPixel(actualPixel))
                }
            }
        }
        return diffImage to mismatchedPixels
    }

    private fun pixelMismatch(
        rgbGolden: Int,
        rgbActual: Int,
        tolerance: Double,
    ): Boolean {
        val diffR = abs(((rgbGolden shr 16) and 0xFF) - ((rgbActual shr 16) and 0xFF))
        val diffG = abs(((rgbGolden shr 8) and 0xFF) - ((rgbActual shr 8) and 0xFF))
        val diffB = abs((rgbGolden and 0xFF) - (rgbActual and 0xFF))
        val normalizedDist = (diffR + diffG + diffB) / (3.0 * 255.0)
        return normalizedDist > tolerance
    }

    private fun dimmedPixel(rgb: Int): Int {
        val rAct = (rgb shr 16) and 0xFF
        val gAct = (rgb shr 8) and 0xFF
        val bAct = rgb and 0xFF
        val gray = (0.299 * rAct + 0.587 * gAct + 0.114 * bAct).toInt()
        val dimmed = (gray / 4 + 30).coerceIn(0, 255)
        return (0xFF shl 24) or (dimmed shl 16) or (dimmed shl 8) or dimmed
    }

    private fun comparisonDetails(
        passed: Boolean,
        mismatchRatio: Double,
        mismatchedPixels: Int,
        totalPixels: Int,
    ): String =
        if (passed) {
            "Match passed: ${(mismatchRatio * 100).formatPercent()}% mismatch ($mismatchedPixels of $totalPixels px)"
        } else {
            "Visual regression detected: ${(mismatchRatio * 100).formatPercent()}% mismatch exceeds tolerance threshold"
        }

    public fun compareFiles(
        goldenFile: File,
        actualFile: File,
        diffFile: File? = null,
        options: VisualDiffOptions = VisualDiffOptions(),
    ): VisualDiffResult {
        require(goldenFile.exists()) { "Golden file does not exist: ${goldenFile.absolutePath}" }
        require(actualFile.exists()) { "Actual file does not exist: ${actualFile.absolutePath}" }

        val golden = ImageIO.read(goldenFile) ?: error("Failed to decode golden image: ${goldenFile.name}")
        val actual = ImageIO.read(actualFile) ?: error("Failed to decode actual image: ${actualFile.name}")

        val result = compare(golden, actual, options)

        if (diffFile != null && result.diffImage != null) {
            diffFile.parentFile?.mkdirs()
            ImageIO.write(result.diffImage, "PNG", diffFile)
        }

        return result
    }

    private fun Double.formatPercent(): String {
        val rounded = (this * 1000.0).toLong() / 1000.0
        return rounded.toString()
    }
}
