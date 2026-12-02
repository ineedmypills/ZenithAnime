package com.pilldev.zenith.desktop.visual

import java.awt.image.BufferedImage
import java.io.File

/**
 * Configuration options for perceptual image comparison.
 *
 * @property pixelTolerance Maximum allowable normalized color distance per channel (0.0 to 1.0)
 *                          to account for subpixel antialiasing differences across rasterizers.
 * @property maxMismatchRatio Maximum allowable fraction of differing pixels (e.g. 0.001 = 0.1%).
 * @property highlightColorRgb ARGB color value for highlighting mismatched pixels in the diff mask.
 */
public data class VisualDiffOptions(
    val pixelTolerance: Double = 0.05,
    val maxMismatchRatio: Double = 0.001,
    val highlightColorRgb: Int = 0xFFFF0050.toInt(),
)

/**
 * Result of a perceptual diff between two images.
 *
 * @property passed True if mismatch ratio is within [VisualDiffOptions.maxMismatchRatio].
 * @property mismatchRatio Fraction of mismatched pixels (0.0 to 1.0).
 * @property mismatchedPixels Total count of differing pixels.
 * @property totalPixels Total pixel count evaluated.
 * @property width Width of evaluated frames.
 * @property height Height of evaluated frames.
 * @property diffImage Generated visual difference image highlighting changes, if computed.
 * @property details Human-readable explanation of the comparison result.
 */
public data class VisualDiffResult(
    val passed: Boolean,
    val mismatchRatio: Double,
    val mismatchedPixels: Int,
    val totalPixels: Int,
    val width: Int,
    val height: Int,
    val diffImage: BufferedImage? = null,
    val details: String = "",
)

/**
 * Summary outcome of a visual regression suite scenario.
 */
public data class VisualScenarioResult(
    val scenarioName: String,
    val passed: Boolean,
    val mismatchRatio: Double,
    val mismatchedPixels: Int,
    val totalPixels: Int,
    val goldenFile: File,
    val actualFile: File,
    val diffFile: File? = null,
    val errorMessage: String? = null,
)
