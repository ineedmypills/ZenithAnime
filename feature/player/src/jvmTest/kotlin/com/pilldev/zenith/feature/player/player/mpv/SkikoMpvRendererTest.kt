package com.pilldev.zenith.feature.player.player.mpv

import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import com.sun.jna.Memory
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkikoMpvRendererTest {
    @Test
    fun testInitialRendererState() {
        val renderer = SkikoMpvRenderer()
        assertFalse(renderer.isAttached.value)
        assertEquals(SkikoMpvRenderer.RenderTier.NONE, renderer.renderTier.value)
        assertNull(renderer.renderedFrame.value)
    }

    @Test
    fun testDetachWithoutAttachIsSafe() {
        val renderer = SkikoMpvRenderer()
        renderer.detach()
        assertFalse(renderer.isAttached.value)
        assertEquals(SkikoMpvRenderer.RenderTier.NONE, renderer.renderTier.value)
    }

    @Test
    fun testCreateRenderParamsGeneratesTerminatedContiguousArray() {
        val typeMem = Memory(8L).apply { setString(0, "opengl") }
        val advMem = Memory(4L).apply { setInt(0, 1) }

        val params = LibMpv.createRenderParams(
            LibMpv.MPV_RENDER_PARAM_API_TYPE to typeMem,
            LibMpv.MPV_RENDER_PARAM_ADVANCED_CONTROL to advMem,
        )

        assertEquals(3, params.size)
        assertEquals(LibMpv.MPV_RENDER_PARAM_API_TYPE, params[0]?.type)
        assertEquals(typeMem, params[0]?.data)
        assertEquals(LibMpv.MPV_RENDER_PARAM_ADVANCED_CONTROL, params[1]?.type)
        assertEquals(advMem, params[1]?.data)
        assertEquals(LibMpv.MPV_RENDER_PARAM_INVALID, params[2]?.type)
        assertNull(params[2]?.data)
    }

    @Test
    fun testSoftwareBitmapPixelInstallation() {
        val width = 120
        val height = 80
        val stride = width * 4
        val rawPixels = ByteArray(stride * height) { index ->
            if (index % 4 == 0) 255.toByte() else 0.toByte()
        }

        val bitmap = Bitmap()
        val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
        val installed = bitmap.installPixels(info, rawPixels, stride)
        assertTrue(installed)

        val imageBitmap = bitmap.asComposeImageBitmap()
        assertNotNull(imageBitmap)
        assertEquals(120, imageBitmap.width)
        assertEquals(80, imageBitmap.height)
    }

    @Test
    fun testRendererReturnsFalseWhenRenderCalledWithoutContext() {
        val renderer = SkikoMpvRenderer()
        val rendered = renderer.renderFrame(1920, 1080)
        assertFalse(rendered)
    }

    @Test
    fun testInstallRgb0AndRgbaPixelsKeepZeroAlphaOpaque() {
        val width = 4
        val height = 4
        val bytes = ByteArray(width * height * 4) { index ->
            when (index % 4) {
                0 -> 200.toByte() // R
                1 -> 100.toByte() // G
                2 -> 50.toByte() // B
                else -> 0.toByte() // Alpha / padding byte must remain opaque
            }
        }
        val swImage = SkikoMpvRenderer.installRgb0Pixels(width, height, bytes)
        assertNotNull(swImage)
        val swPixel = swImage.toAwtImage().getRGB(0, 0)
        assertEquals(255, (swPixel ushr 24) and 0xFF, "rgb0 padding byte must render opaque")

        val glImage = SkikoMpvRenderer.installRgbaPixels(width, height, bytes)
        assertNotNull(glImage)
        val glPixel = glImage.toAwtImage().getRGB(0, 0)
        assertEquals(255, (glPixel ushr 24) and 0xFF, "OpenGL FBO RGBA readout must render opaque")
        assertEquals(200, (glPixel ushr 16) and 0xFF)
        assertEquals(100, (glPixel ushr 8) and 0xFF)
        assertEquals(50, glPixel and 0xFF)
    }
}
