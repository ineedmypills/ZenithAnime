package com.pilldev.zenith.desktop.control

import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import org.jetbrains.skiko.SkiaLayer
import java.awt.Color
import java.awt.Component
import java.awt.Container
import java.awt.image.BufferedImage

/**
 * In-process Skia layer frame buffer extractor for the Zenith Control Protocol.
 * Captures all Skia layers and Composables cleanly without Robot deadlocks or OS sharing prompts.
 */
public object ControlWindowCapture {
    public fun capture(window: ComposeWindow): BufferedImage {
        val skiaLayers = findAllSkiaLayers(window)
        val validBitmaps = skiaLayers
            .mapNotNull { layer ->
                runCatching { layer.screenshot() }.getOrNull()
            }.filter { it.width > 0 && it.height > 0 }

        val hasVisibleContent = validBitmaps.any { bitmap ->
            hasNonTransparentPixels(bitmap.asComposeImageBitmap().toAwtImage())
        }

        if (hasVisibleContent) {
            val primary = validBitmaps.first()
            val result = BufferedImage(primary.width, primary.height, BufferedImage.TYPE_INT_ARGB)
            val g2d = result.createGraphics()
            try {
                g2d.color = Color(0x08, 0x08, 0x08)
                g2d.fillRect(0, 0, primary.width, primary.height)
                for (bitmap in validBitmaps) {
                    val img = bitmap.asComposeImageBitmap().toAwtImage()
                    g2d.drawImage(img, 0, 0, null)
                }
            } finally {
                g2d.dispose()
            }
            return result
        }

        // Direct Swing/AWT component tree rendering fallback (guaranteed deadlock-free)
        val w = window.width.coerceAtLeast(1)
        val h = window.height.coerceAtLeast(1)
        val fallback = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g2d = fallback.createGraphics()
        try {
            g2d.color = Color(0x08, 0x08, 0x08)
            g2d.fillRect(0, 0, w, h)
            window.paint(g2d)
        } finally {
            g2d.dispose()
        }
        return fallback
    }

    private fun hasNonTransparentPixels(image: BufferedImage): Boolean {
        val w = image.width
        val h = image.height
        val stepX = (w / 32).coerceAtLeast(1)
        val stepY = (h / 32).coerceAtLeast(1)
        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val alpha = (image.getRGB(x, y) ushr 24) and 0xFF
                if (alpha > 10) return true
            }
        }
        return false
    }

    internal fun findSkiaLayer(component: Component): SkiaLayer? = findAllSkiaLayers(component).firstOrNull()

    internal fun findAllSkiaLayers(component: Component): List<SkiaLayer> {
        val layers = mutableListOf<SkiaLayer>()

        fun recurse(c: Component) {
            if (c is SkiaLayer) {
                layers.add(c)
            }
            if (c is Container) {
                for (child in c.components) {
                    recurse(child)
                }
            }
        }
        recurse(component)
        return layers
    }
}
