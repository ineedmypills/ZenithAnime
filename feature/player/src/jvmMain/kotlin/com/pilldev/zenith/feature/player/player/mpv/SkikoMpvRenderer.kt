package com.pilldev.zenith.feature.player.player.mpv

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import co.touchlab.kermit.Logger
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.NativeLong
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Multiplatform Skiko & Compose MPV tiered renderer:
 * - Tier 1 ([RenderTier.OPENGL]): Hardware-accelerated headless EGL + OpenGL 4.3 FBO executing all GLSL/compute shaders.
 * - Tier 2 ([RenderTier.SOFTWARE]): Universal CPU buffer fallback on hosts without headless EGL/OpenGL.
 */
public class SkikoMpvRenderer(
    private val onRedrawRequested: (() -> Unit)? = null,
) {
    public enum class RenderTier {
        NONE,
        OPENGL,
        SOFTWARE,
    }

    private val logger = Logger.withTag("SkikoMpvRenderer")

    private val _renderTier = MutableStateFlow(RenderTier.NONE)
    public val renderTier: StateFlow<RenderTier> = _renderTier.asStateFlow()

    private val _isAttached = MutableStateFlow(false)
    public val isAttached: StateFlow<Boolean> = _isAttached.asStateFlow()

    private val _renderedFrame = MutableStateFlow<ImageBitmap?>(null)
    public val renderedFrame: StateFlow<ImageBitmap?> = _renderedFrame.asStateFlow()

    private val renderExecutor =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "zenith-mpv-render").apply { isDaemon = true }
        }

    private var renderContext: Pointer? = null
    private var glSession: EglOpenGlSession? = null
    private var glInitParams: MpvOpenGLInitParamsStructure? = null
    private var glFboStruct: MpvOpenGLFboStructure? = null
    private var glFlipYMem: Memory? = null
    private var updateCallback: MpvRenderUpdateCallback? = null
    private var activeRedrawCallback: (() -> Unit)? = null

    private val callGate = MpvCallGate()
    private val needsRender = AtomicBoolean(false)

    // Reusable native & JVM buffers across frames
    private var cachedWidth: Int = 0
    private var cachedHeight: Int = 0
    private var cachedBuffer: Memory? = null
    private var cachedPixelBytes: ByteArray? = null
    private var cachedSizeMem: Memory? = null
    private var cachedFormatMem: Memory? = null
    private var cachedStrideMem: Memory? = null
    private var cachedParams: Array<MpvRenderParamStructure?>? = null

    public fun attach(
        mpvHandle: Pointer,
        onRedraw: (() -> Unit)? = null,
    ): Boolean =
        runOnRenderThread {
            detachInternal()
            val lib = LibMpv.INSTANCE
            if (lib == null) {
                logger.w { "Cannot attach renderer: LibMpv instance is null" }
                return@runOnRenderThread false
            }

            val attachedGl = tryAttachOpenGl(lib, mpvHandle)
            val attached = attachedGl || tryAttachSoftware(lib, mpvHandle)
            if (!attached) {
                return@runOnRenderThread false
            }

            val ctx = renderContext ?: return@runOnRenderThread false
            activeRedrawCallback = onRedraw ?: onRedrawRequested
            callGate.reopen()

            val callback =
                MpvRenderUpdateCallback { _ ->
                    // Invoked from internal libmpv thread without GL context: only flag and schedule redraw.
                    needsRender.set(true)
                    javax.swing.SwingUtilities.invokeLater {
                        activeRedrawCallback?.invoke()
                    }
                }
            updateCallback = callback
            lib.mpvRenderContextSetUpdateCallback(ctx, callback, null)

            _isAttached.value = true
            logger.i { "SkikoMpvRenderer attached in ${_renderTier.value} tier" }
            true
        }

    private fun tryAttachOpenGl(
        lib: LibMpv,
        mpvHandle: Pointer,
    ): Boolean {
        val session = EglOpenGlSession.tryCreate() ?: return false
        val apiTypeMem = Memory(8L).apply { setString(0, LibMpv.MPV_RENDER_API_TYPE_OPENGL) }
        val advancedControlMem = Memory(4L).apply { setInt(0, 1) }
        val initStruct =
            MpvOpenGLInitParamsStructure().apply {
                getProcAddress = session.procAddressCallback
                getProcAddressCtx = null
                write()
            }
        val initParams =
            LibMpv.createRenderParams(
                LibMpv.MPV_RENDER_PARAM_API_TYPE to apiTypeMem,
                LibMpv.MPV_RENDER_PARAM_OPENGL_INIT_PARAMS to initStruct.pointer,
                LibMpv.MPV_RENDER_PARAM_ADVANCED_CONTROL to advancedControlMem,
            )

        val ctxRef = PointerByReference()
        val result = runCatching { lib.mpvRenderContextCreate(ctxRef, mpvHandle, initParams) }.getOrDefault(-1)
        val created = ctxRef.value
        if (result < 0 || created == null) {
            logger.w { "OpenGL mpv_render_context_create failed ($result), falling back to software tier" }
            session.release()
            return false
        }

        renderContext = created
        glSession = session
        glInitParams = initStruct
        _renderTier.value = RenderTier.OPENGL
        return true
    }

    private fun tryAttachSoftware(
        lib: LibMpv,
        mpvHandle: Pointer,
    ): Boolean {
        val apiTypeMem = Memory(4L).apply { setString(0, LibMpv.MPV_RENDER_API_TYPE_SW) }
        val advancedControlMem = Memory(4L).apply { setInt(0, 1) }
        val initParams =
            LibMpv.createRenderParams(
                LibMpv.MPV_RENDER_PARAM_API_TYPE to apiTypeMem,
                LibMpv.MPV_RENDER_PARAM_ADVANCED_CONTROL to advancedControlMem,
            )

        val ctxRef = PointerByReference()
        val result = runCatching { lib.mpvRenderContextCreate(ctxRef, mpvHandle, initParams) }.getOrDefault(-1)
        val created = ctxRef.value
        if (result < 0 || created == null) {
            logger.w { "Software mpv_render_context_create failed with error code $result" }
            return false
        }

        renderContext = created
        _renderTier.value = RenderTier.SOFTWARE
        return true
    }

    public fun detach() {
        callGate.closeWhenIdle(onWaitStep = { Thread.yield() }) {
            runOnRenderThread {
                detachInternal()
            }
        }
    }

    private fun detachInternal() {
        val ctx = renderContext
        if (ctx != null) {
            val lib = LibMpv.INSTANCE
            glSession?.makeCurrent()
            runCatching {
                lib?.mpvRenderContextSetUpdateCallback(ctx, null, null)
                lib?.mpvRenderContextFree(ctx)
            }.let { }
            renderContext = null
        }
        glSession?.release()
        glSession = null
        glInitParams = null
        glFboStruct = null
        glFlipYMem = null
        updateCallback = null
        activeRedrawCallback = null
        _isAttached.value = false
        _renderTier.value = RenderTier.NONE
        _renderedFrame.value = null
        needsRender.set(false)

        cachedBuffer = null
        cachedPixelBytes = null
        cachedSizeMem = null
        cachedFormatMem = null
        cachedStrideMem = null
        cachedParams = null
        cachedWidth = 0
        cachedHeight = 0
    }

    public fun renderFrame(
        width: Int,
        height: Int,
    ): Boolean =
        callGate.withCall(onClosed = { false }) {
            if (!_isAttached.value || renderContext == null) return@withCall false
            val targetW = width.coerceAtLeast(32)
            val targetH = height.coerceAtLeast(32)

            runOnRenderThread {
                val ctx = renderContext ?: return@runOnRenderThread false
                val lib = LibMpv.INSTANCE ?: return@runOnRenderThread false

                val updateFlags = runCatching { lib.mpvRenderContextUpdate(ctx) }.getOrDefault(0L)
                val shouldRender = needsRender.getAndSet(false) || (updateFlags and LibMpv.MPV_RENDER_UPDATE_FRAME) != 0L
                if (!shouldRender && _renderedFrame.value != null && cachedWidth == targetW && cachedHeight == targetH) {
                    return@runOnRenderThread false
                }

                when (_renderTier.value) {
                    RenderTier.OPENGL -> renderOpenGlFrame(lib, ctx, targetW, targetH)
                    RenderTier.SOFTWARE -> renderSoftwareFrame(lib, ctx, targetW, targetH)
                    RenderTier.NONE -> false
                }
            }
        }

    private fun renderOpenGlFrame(
        lib: LibMpv,
        ctx: Pointer,
        targetW: Int,
        targetH: Int,
    ): Boolean {
        val session = glSession ?: return false
        if (!session.makeCurrent()) return false
        val fbo = session.ensureFbo(targetW, targetH)
        if (fbo == 0) return false

        val stride = targetW * 4
        val byteCount = stride * targetH
        if (cachedWidth != targetW || cachedHeight != targetH || cachedBuffer == null || cachedPixelBytes == null) {
            cachedWidth = targetW
            cachedHeight = targetH
            cachedBuffer = Memory(byteCount.toLong())
            cachedPixelBytes = ByteArray(byteCount)
            val fboStruct =
                MpvOpenGLFboStructure().apply {
                    this.fbo = fbo
                    this.w = targetW
                    this.h = targetH
                    this.internalFormat = EglOpenGlSession.GL_RGBA8
                    write()
                }
            // flip_y = 0 places video top row at OpenGL FBO row 0 so glReadPixels outputs top-down pixels directly.
            val flipMem = Memory(4L).apply { setInt(0, 0) }
            glFboStruct = fboStruct
            glFlipYMem = flipMem
            cachedParams =
                LibMpv.createRenderParams(
                    LibMpv.MPV_RENDER_PARAM_OPENGL_FBO to fboStruct.pointer,
                    LibMpv.MPV_RENDER_PARAM_FLIP_Y to flipMem,
                )
        } else {
            glFboStruct?.let { fboStruct ->
                if (fboStruct.fbo != fbo) {
                    fboStruct.fbo = fbo
                    fboStruct.write()
                }
            }
        }

        val rc = runCatching { lib.mpvRenderContextRender(ctx, cachedParams) }.getOrDefault(-1)
        if (rc < 0) return false

        val nativeBuf = cachedBuffer ?: return false
        val bytes = cachedPixelBytes ?: return false
        session.readRgbaPixels(targetW, targetH, nativeBuf)
        nativeBuf.read(0L, bytes, 0, byteCount)
        val bitmap = installRgbaPixels(targetW, targetH, bytes) ?: return false
        _renderedFrame.value = bitmap
        return true
    }

    private fun renderSoftwareFrame(
        lib: LibMpv,
        ctx: Pointer,
        targetW: Int,
        targetH: Int,
    ): Boolean {
        val stride = targetW * 4
        val byteCount = stride * targetH
        if (cachedWidth != targetW || cachedHeight != targetH || cachedBuffer == null || cachedPixelBytes == null) {
            cachedWidth = targetW
            cachedHeight = targetH
            cachedBuffer = Memory(byteCount.toLong())
            cachedPixelBytes = ByteArray(byteCount)
            cachedSizeMem =
                Memory(8L).apply {
                    setInt(0, targetW)
                    setInt(4, targetH)
                }
            cachedFormatMem = Memory(5L).apply { setString(0, "rgb0") }
            cachedStrideMem =
                Memory(Native.SIZE_T_SIZE.toLong()).apply {
                    setNativeLong(0, NativeLong(stride.toLong()))
                }
            cachedParams =
                LibMpv.createRenderParams(
                    LibMpv.MPV_RENDER_PARAM_SW_SIZE to cachedSizeMem,
                    LibMpv.MPV_RENDER_PARAM_SW_FORMAT to cachedFormatMem,
                    LibMpv.MPV_RENDER_PARAM_SW_STRIDE to cachedStrideMem,
                    LibMpv.MPV_RENDER_PARAM_SW_POINTER to cachedBuffer,
                )
        }

        val renderResult = runCatching { lib.mpvRenderContextRender(ctx, cachedParams) }.getOrDefault(-1)
        if (renderResult < 0) return false

        val nativeBuf = cachedBuffer ?: return false
        val bytes = cachedPixelBytes ?: return false
        nativeBuf.read(0L, bytes, 0, byteCount)
        val imageBitmap = installRgb0Pixels(targetW, targetH, bytes) ?: return false
        _renderedFrame.value = imageBitmap
        return true
    }

    private fun <T> runOnRenderThread(block: () -> T): T =
        if (Thread.currentThread().name == "zenith-mpv-render") {
            block()
        } else {
            renderExecutor.submit(Callable { block() }).get()
        }

    internal companion object {
        internal fun installRgb0Pixels(
            width: Int,
            height: Int,
            bytes: ByteArray,
        ): ImageBitmap? {
            val stride = width * 4
            val bitmap = Bitmap()
            // libmpv "rgb0" leaves byte 3 as 0x00 padding, so RGB_888X + OPAQUE treats every pixel as opaque.
            val info = ImageInfo(width, height, ColorType.RGB_888X, ColorAlphaType.OPAQUE)
            return if (bitmap.installPixels(info, bytes, stride)) {
                bitmap.setImmutable()
                bitmap.asComposeImageBitmap()
            } else {
                null
            }
        }

        internal fun installRgbaPixels(
            width: Int,
            height: Int,
            bytes: ByteArray,
        ): ImageBitmap? {
            val stride = width * 4
            val bitmap = Bitmap()
            // Treat byte 3 of GL_RGBA readout as X padding so custom shaders writing alpha=0 never make frames transparent.
            val info = ImageInfo(width, height, ColorType.RGB_888X, ColorAlphaType.OPAQUE)
            return if (bitmap.installPixels(info, bytes, stride)) {
                bitmap.setImmutable()
                bitmap.asComposeImageBitmap()
            } else {
                null
            }
        }
    }
}
