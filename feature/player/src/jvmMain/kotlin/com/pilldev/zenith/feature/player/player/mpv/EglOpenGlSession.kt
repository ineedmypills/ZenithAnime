package com.pilldev.zenith.feature.player.player.mpv

import co.touchlab.kermit.Logger
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference

internal interface LibEgl : Library {
    fun eglGetDisplay(displayId: Pointer?): Pointer?

    fun eglInitialize(
        dpy: Pointer?,
        major: IntByReference?,
        minor: IntByReference?,
    ): Int

    fun eglBindAPI(api: Int): Int

    fun eglChooseConfig(
        dpy: Pointer?,
        attribList: IntArray?,
        configs: PointerByReference?,
        configSize: Int,
        numConfig: IntByReference?,
    ): Int

    fun eglCreateContext(
        dpy: Pointer?,
        config: Pointer?,
        shareContext: Pointer?,
        attribList: IntArray?,
    ): Pointer?

    fun eglCreatePbufferSurface(
        dpy: Pointer?,
        config: Pointer?,
        attribList: IntArray?,
    ): Pointer?

    fun eglMakeCurrent(
        dpy: Pointer?,
        draw: Pointer?,
        read: Pointer?,
        ctx: Pointer?,
    ): Int

    fun eglDestroySurface(
        dpy: Pointer?,
        surface: Pointer?,
    ): Int

    fun eglDestroyContext(
        dpy: Pointer?,
        ctx: Pointer?,
    ): Int

    fun eglGetProcAddress(procname: String?): Pointer?
}

internal interface LibDesktopGl : Library {
    fun glGenFramebuffers(
        n: Int,
        ids: IntByReference?,
    )

    fun glDeleteFramebuffers(
        n: Int,
        ids: IntByReference?,
    )

    fun glBindFramebuffer(
        target: Int,
        framebuffer: Int,
    )

    fun glFramebufferTexture2D(
        target: Int,
        attachment: Int,
        textarget: Int,
        texture: Int,
        level: Int,
    )

    fun glCheckFramebufferStatus(target: Int): Int

    fun glGenTextures(
        n: Int,
        textures: IntByReference?,
    )

    fun glDeleteTextures(
        n: Int,
        textures: IntByReference?,
    )

    fun glBindTexture(
        target: Int,
        texture: Int,
    )

    fun glTexImage2D(
        target: Int,
        level: Int,
        internalFormat: Int,
        width: Int,
        height: Int,
        border: Int,
        format: Int,
        type: Int,
        pixels: Pointer?,
    )

    fun glTexParameteri(
        target: Int,
        pname: Int,
        param: Int,
    )

    fun glPixelStorei(
        pname: Int,
        param: Int,
    )

    fun glReadPixels(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        format: Int,
        type: Int,
        pixels: Pointer?,
    )
}

/**
 * Offscreen hardware-accelerated EGL + OpenGL 4.3 FBO session for Tier 1 `libmpv` rendering.
 * Executes real-time GLSL and compute shaders (ArtCNN, Anime4K, RAVU, CAS, KrigBilateral)
 * without heavyweight X11/Wayland window embedding.
 */
internal class EglOpenGlSession private constructor(
    private val egl: LibEgl,
    private val gl: LibDesktopGl,
    private val glNativeLib: NativeLibrary?,
    private val display: Pointer,
    private val surface: Pointer,
    private val context: Pointer,
) {
    private var fboId: Int = 0
    private var texId: Int = 0
    private var fboWidth: Int = 0
    private var fboHeight: Int = 0

    val procAddressCallback: MpvOpenGLInitParamsStructure.OpenGlGetProcAddressCallback =
        MpvOpenGLInitParamsStructure.OpenGlGetProcAddressCallback { _, name ->
            if (name.isNullOrEmpty()) {
                null
            } else {
                egl.eglGetProcAddress(name)
                    ?: runCatching { glNativeLib?.getFunction(name) }.getOrNull()
            }
        }

    fun makeCurrent(): Boolean = egl.eglMakeCurrent(display, surface, surface, context) != 0

    fun ensureFbo(
        width: Int,
        height: Int,
    ): Int {
        if (fboId != 0 && fboWidth == width && fboHeight == height) {
            return fboId
        }
        destroyFbo()

        val fboRef = IntByReference()
        val texRef = IntByReference()
        gl.glGenFramebuffers(1, fboRef)
        gl.glGenTextures(1, texRef)
        val newFbo = fboRef.value
        val newTex = texRef.value
        if (newFbo == 0 || newTex == 0) {
            destroyIds(newFbo, newTex)
            return 0
        }

        gl.glBindTexture(GL_TEXTURE_2D, newTex)
        gl.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
        gl.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        gl.glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)

        gl.glBindFramebuffer(GL_FRAMEBUFFER, newFbo)
        gl.glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, newTex, 0)
        val status = gl.glCheckFramebufferStatus(GL_FRAMEBUFFER)
        gl.glBindFramebuffer(GL_FRAMEBUFFER, 0)
        gl.glBindTexture(GL_TEXTURE_2D, 0)

        if (status != GL_FRAMEBUFFER_COMPLETE) {
            destroyIds(newFbo, newTex)
            return 0
        }

        fboId = newFbo
        texId = newTex
        fboWidth = width
        fboHeight = height
        return fboId
    }

    fun readRgbaPixels(
        width: Int,
        height: Int,
        targetBuffer: Memory,
    ) {
        gl.glBindFramebuffer(GL_FRAMEBUFFER, fboId)
        gl.glPixelStorei(GL_PACK_ALIGNMENT, 1)
        gl.glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, targetBuffer)
        gl.glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    fun release() {
        runCatching {
            makeCurrent()
            destroyFbo()
            egl.eglMakeCurrent(display, null, null, null)
            egl.eglDestroySurface(display, surface)
            egl.eglDestroyContext(display, context)
        }.let { }
    }

    private fun destroyFbo() {
        destroyIds(fboId, texId)
        fboId = 0
        texId = 0
        fboWidth = 0
        fboHeight = 0
    }

    private fun destroyIds(
        fbo: Int,
        tex: Int,
    ) {
        if (fbo != 0) gl.glDeleteFramebuffers(1, IntByReference(fbo))
        if (tex != 0) gl.glDeleteTextures(1, IntByReference(tex))
    }

    companion object {
        const val GL_RGBA8: Int = 0x8058
        private const val EGL_OPENGL_API = 0x30A2
        private const val EGL_RENDERABLE_TYPE = 0x3040
        private const val EGL_OPENGL_BIT = 0x0008
        private const val EGL_SURFACE_TYPE = 0x3033
        private const val EGL_PBUFFER_BIT = 0x0001
        private const val EGL_RED_SIZE = 0x3024
        private const val EGL_GREEN_SIZE = 0x3023
        private const val EGL_BLUE_SIZE = 0x3022
        private const val EGL_ALPHA_SIZE = 0x3021
        private const val EGL_WIDTH = 0x3057
        private const val EGL_HEIGHT = 0x3056
        private const val EGL_CONTEXT_MAJOR_VERSION = 0x3098
        private const val EGL_CONTEXT_MINOR_VERSION = 0x30FB
        private const val EGL_NONE = 0x3038

        private const val GL_TEXTURE_2D = 0x0DE1
        private const val GL_TEXTURE_MIN_FILTER = 0x2801
        private const val GL_TEXTURE_MAG_FILTER = 0x2800
        private const val GL_LINEAR = 0x2601
        private const val GL_RGBA = 0x1908
        private const val GL_UNSIGNED_BYTE = 0x1401
        private const val GL_FRAMEBUFFER = 0x8D40
        private const val GL_COLOR_ATTACHMENT0 = 0x8CE0
        private const val GL_FRAMEBUFFER_COMPLETE = 0x8CD5
        private const val GL_PACK_ALIGNMENT = 0x0D05

        private val logger = Logger.withTag("EglOpenGlSession")

        fun tryCreate(): EglOpenGlSession? {
            val os = System.getProperty("os.name", "").lowercase()
            if (!os.contains("linux")) return null

            return runCatching {
                val egl = loadLibrary(listOf("EGL", "libEGL.so.1", "libEGL.so"), LibEgl::class.java) ?: return null
                val glName = listOf("GL", "libGL.so.1", "libGL.so").firstOrNull { canLoadNative(it) } ?: return null
                val gl = Native.load(glName, LibDesktopGl::class.java)
                val glNative = runCatching { NativeLibrary.getInstance(glName) }.getOrNull()

                val dpy = egl.eglGetDisplay(null) ?: return null
                val major = IntByReference()
                val minor = IntByReference()
                if (egl.eglInitialize(dpy, major, minor) == 0) return null
                if (egl.eglBindAPI(EGL_OPENGL_API) == 0) return null

                val configAttribs =
                    intArrayOf(
                        EGL_RENDERABLE_TYPE, EGL_OPENGL_BIT,
                        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
                        EGL_RED_SIZE, 8,
                        EGL_GREEN_SIZE, 8,
                        EGL_BLUE_SIZE, 8,
                        EGL_ALPHA_SIZE, 8,
                        EGL_NONE,
                    )
                val configRef = PointerByReference()
                val numConfigs = IntByReference()
                if (egl.eglChooseConfig(dpy, configAttribs, configRef, 1, numConfigs) == 0 || numConfigs.value <= 0) {
                    return null
                }
                val config = configRef.value ?: return null

                val context =
                    createGlContext(egl, dpy, config, 4, 3)
                        ?: createGlContext(egl, dpy, config, 4, 0)
                        ?: createGlContext(egl, dpy, config, 3, 3)
                        ?: return null

                val pbufferAttribs = intArrayOf(EGL_WIDTH, 16, EGL_HEIGHT, 16, EGL_NONE)
                val surface = egl.eglCreatePbufferSurface(dpy, config, pbufferAttribs)
                if (surface == null) {
                    egl.eglDestroyContext(dpy, context)
                    return null
                }
                if (egl.eglMakeCurrent(dpy, surface, surface, context) == 0) {
                    egl.eglDestroySurface(dpy, surface)
                    egl.eglDestroyContext(dpy, context)
                    return null
                }

                logger.i { "Initialized headless EGL ${major.value}.${minor.value} OpenGL FBO session" }
                EglOpenGlSession(egl, gl, glNative, dpy, surface, context)
            }.onFailure { error ->
                logger.w(error) { "Headless EGL OpenGL initialization failed, falling back to software tier" }
            }.getOrNull()
        }

        private fun createGlContext(
            egl: LibEgl,
            dpy: Pointer,
            config: Pointer,
            major: Int,
            minor: Int,
        ): Pointer? {
            val attribs =
                intArrayOf(
                    EGL_CONTEXT_MAJOR_VERSION, major,
                    EGL_CONTEXT_MINOR_VERSION, minor,
                    EGL_NONE,
                )
            return egl.eglCreateContext(dpy, config, null, attribs)
        }

        private fun <T : Library> loadLibrary(
            candidates: List<String>,
            iface: Class<T>,
        ): T? {
            for (name in candidates) {
                val lib = runCatching { Native.load(name, iface) }.getOrNull()
                if (lib != null) return lib
            }
            return null
        }

        private fun canLoadNative(name: String): Boolean = runCatching { NativeLibrary.getInstance(name) }.isSuccess
    }
}
