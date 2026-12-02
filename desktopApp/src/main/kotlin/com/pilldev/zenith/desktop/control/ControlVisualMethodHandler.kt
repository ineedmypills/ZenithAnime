package com.pilldev.zenith.desktop.control

import androidx.compose.ui.awt.ComposeWindow
import com.pilldev.zenith.desktop.visual.PerceptualImageDiff
import com.pilldev.zenith.desktop.visual.VisualDiffOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import javax.imageio.ImageIO

internal class ControlVisualMethodHandler(
    private val getWindow: () -> ComposeWindow?,
) {
    suspend fun handleScreenshot(params: JsonObject): JsonObject {
        val path = requireNotNull(params["path"]?.jsonPrimitive?.content) { "Missing 'path'" }
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        val targetFile = File(path).apply { parentFile?.mkdirs() }

        val startMs = System.currentTimeMillis()
        val captured = withContext(Dispatchers.Main) { ControlWindowCapture.capture(window) }
        co.touchlab.kermit.Logger.withTag("ControlMethodHandler").i {
            "handleScreenshot: captured image ${captured.width}x${captured.height} in ${System.currentTimeMillis() - startMs}ms"
        }

        ImageIO.write(captured, "PNG", targetFile)
        return buildJsonObject {
            put("captured", JsonPrimitive(true))
            put("path", JsonPrimitive(targetFile.absolutePath))
            put("width", JsonPrimitive(captured.width))
            put("height", JsonPrimitive(captured.height))
            put("bytes", JsonPrimitive(targetFile.length()))
        }
    }

    suspend fun handleAssertVisual(params: JsonObject): JsonObject {
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        val goldenPath = requireNotNull(params["goldenPath"]?.jsonPrimitive?.content) { "Missing 'goldenPath'" }
        val goldenFile = File(goldenPath)
        require(goldenFile.exists()) { "Golden file does not exist: $goldenPath" }

        val tolerance = params["tolerance"]?.jsonPrimitive?.doubleOrNull ?: 0.05
        val maxMismatchRatio = params["maxMismatchRatio"]?.jsonPrimitive?.doubleOrNull ?: 0.001
        val diffPath = params["diffPath"]?.jsonPrimitive?.content
        val actualPath = params["actualPath"]?.jsonPrimitive?.content

        val captured = withContext(Dispatchers.Main) { ControlWindowCapture.capture(window) }

        if (actualPath != null) {
            val actualFile = File(actualPath).apply { parentFile?.mkdirs() }
            ImageIO.write(captured, "PNG", actualFile)
        }

        val golden = ImageIO.read(goldenFile) ?: error("Failed to decode golden image: ${goldenFile.name}")
        val options = VisualDiffOptions(pixelTolerance = tolerance, maxMismatchRatio = maxMismatchRatio)
        val result = PerceptualImageDiff.compare(golden, captured, options)

        if (diffPath != null && result.diffImage != null) {
            val diffFile = File(diffPath).apply { parentFile?.mkdirs() }
            ImageIO.write(result.diffImage, "PNG", diffFile)
        }

        return buildJsonObject {
            put("passed", JsonPrimitive(result.passed))
            put("mismatchRatio", JsonPrimitive(result.mismatchRatio))
            put("mismatchedPixels", JsonPrimitive(result.mismatchedPixels))
            put("totalPixels", JsonPrimitive(result.totalPixels))
            put("width", JsonPrimitive(result.width))
            put("height", JsonPrimitive(result.height))
            put("details", JsonPrimitive(result.details))
            if (actualPath != null) put("actualPath", JsonPrimitive(actualPath))
            if (diffPath != null) put("diffPath", JsonPrimitive(diffPath))
        }
    }

    suspend fun handleRecordGolden(params: JsonObject): JsonObject {
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        val goldenPath = requireNotNull(
            params["goldenPath"]?.jsonPrimitive?.content ?: params["path"]?.jsonPrimitive?.content
        ) { "Missing 'goldenPath' or 'path'" }
        val goldenFile = File(goldenPath).apply { parentFile?.mkdirs() }

        val captured = withContext(Dispatchers.Main) { ControlWindowCapture.capture(window) }
        ImageIO.write(captured, "PNG", goldenFile)

        return buildJsonObject {
            put("recorded", JsonPrimitive(true))
            put("path", JsonPrimitive(goldenFile.absolutePath))
            put("width", JsonPrimitive(captured.width))
            put("height", JsonPrimitive(captured.height))
            put("bytes", JsonPrimitive(goldenFile.length()))
        }
    }
}
