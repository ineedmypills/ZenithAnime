package com.pilldev.zenith.feature.player.player

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.mpv.DesktopMpvPlatform
import com.pilldev.zenith.feature.player.player.mpv.JnaMpvEngine
import com.pilldev.zenith.feature.player.player.mpv.MpvDetector
import com.pilldev.zenith.feature.player.player.mpv.MpvEngine
import com.pilldev.zenith.feature.player.player.mpv.MpvInstallGuide
import com.pilldev.zenith.feature.player.player.mpv.MpvShaderLibrary
import com.pilldev.zenith.feature.player.player.mpv.SkikoMpvRenderer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okio.Path.Companion.toPath
import java.awt.Canvas
import java.io.File
import javax.imageio.ImageIO

public class DesktopZenithPlayer private constructor(
    private val appDispatchers: AppDispatchers,
    private val playerSettings: PlayerSettingsRepository?,
    public val mpvRenderer: SkikoMpvRenderer,
) : MpvZenithPlayer(
        appDispatchers = appDispatchers,
        playerSettings = playerSettings,
        platform =
            DesktopMpvPlatform(
                playerSettings = playerSettings,
                softwareRenderTierProvider = { mpvRenderer.renderTier.value == SkikoMpvRenderer.RenderTier.SOFTWARE },
            ),
        shaderLibrary =
            MpvShaderLibrary(
                targetDir = (System.getProperty("user.home", ".") + "/.zenith/shaders").toPath(),
                playerSettings = playerSettings,
                sourceProvider = { fileName ->
                    DesktopZenithPlayer::class.java.classLoader
                        ?.getResourceAsStream("shaders/$fileName")
                        ?.bufferedReader()
                        ?.use { it.readText() }
                },
                isMobile = false,
            ),
    ) {
    public constructor(
        appDispatchers: AppDispatchers,
        playerSettings: PlayerSettingsRepository? = null,
    ) : this(
        appDispatchers = appDispatchers,
        playerSettings = playerSettings,
        mpvRenderer = SkikoMpvRenderer(),
    )

    private val _volume = MutableStateFlow(100)
    override val volume: StateFlow<Int> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    public val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _mpvGuide = MutableStateFlow(MpvDetector.getGuide())
    public val mpvGuide: StateFlow<MpvInstallGuide> = _mpvGuide.asStateFlow()

    private val _isSoftwareRenderTier = MutableStateFlow(false)
    override val isSoftwareRenderTier: StateFlow<Boolean> = _isSoftwareRenderTier.asStateFlow()

    public val renderedFrame: StateFlow<androidx.compose.ui.graphics.ImageBitmap?> = mpvRenderer.renderedFrame
    public val isRenderApiActive: StateFlow<Boolean> = mpvRenderer.isAttached

    private val tempAmbientFile by lazy {
        File(System.getProperty("java.io.tmpdir"), "zenith_desktop_ambient.jpg")
    }

    private var lastRedrawCallback: (() -> Unit)? = null
    private var attachedCanvas: Canvas? = null

    public fun checkMpvAvailability(): MpvInstallGuide = MpvDetector.getGuide(forceRefresh = true).also { _mpvGuide.value = it }

    override fun recreateEngineForBackendChange() {
        if (isReleased) return
        val canvas = attachedCanvas
        if (mpvRenderer.isAttached.value) {
            detachRenderer()
            detachEngine()
            attachRenderer(lastRedrawCallback)
        } else if (canvas != null && canvas.isDisplayable) {
            detachEngine()
            attachCanvas(canvas)
        }
    }

    public fun attachRenderer(onRedraw: (() -> Unit)? = null): Boolean {
        if (isReleased) return false
        lastRedrawCallback = onRedraw
        if (engine == null) {
            val options =
                initialOptions()
                    .filterNot { it.first == "wid" || it.first == "vo" || it.first == "gpu-context" } +
                    listOf("vo" to "libmpv")
            val newEngine = JnaMpvEngine.create(options)
            if (newEngine != null) {
                attachEngine(newEngine)
            }
        }
        val jnaEngine = engine as? JnaMpvEngine ?: return false
        val attached = mpvRenderer.attach(jnaEngine.mpvHandle, onRedraw)
        _isSoftwareRenderTier.value = mpvRenderer.renderTier.value == SkikoMpvRenderer.RenderTier.SOFTWARE
        return attached
    }

    public fun detachRenderer() {
        mpvRenderer.detach()
        _isSoftwareRenderTier.value = false
    }

    public fun renderFrame(
        width: Int,
        height: Int
    ): Boolean = mpvRenderer.renderFrame(width, height)

    public fun attachCanvas(canvas: Canvas) {
        if (isReleased) return
        attachedCanvas = canvas

        fun bindDisplayableCanvas() {
            if (!canvas.isDisplayable) return
            val wid =
                runCatching {
                    com.sun.jna.Native
                        .getComponentID(canvas)
                }.getOrDefault(0L)
            if (wid <= 0L) return

            val isLinux = System.getProperty("os.name", "").lowercase().contains("linux")
            val platformOptions = listOfNotNull(
                "wid" to wid.toString(),
                if (isLinux) "gpu-context" to "x11egl,x11vk,x11,auto" else null,
            )
            val options = initialOptions().filterNot { it.first == "gpu-context" && isLinux } + platformOptions
            val engine = JnaMpvEngine.create(options) ?: return
            attachEngine(engine)
        }

        if (canvas.isDisplayable) {
            bindDisplayableCanvas()
        } else {
            canvas.addHierarchyListener(object : java.awt.event.HierarchyListener {
                override fun hierarchyChanged(e: java.awt.event.HierarchyEvent) {
                    if ((
                            e.changeFlags and java.awt.event.HierarchyEvent.DISPLAYABILITY_CHANGED
                                .toLong()
                        ) != 0L &&
                        canvas.isDisplayable
                    ) {
                        canvas.removeHierarchyListener(this)
                        bindDisplayableCanvas()
                    }
                }
            })
        }
    }

    public fun detachCanvas() {
        try {
            setMpvProperty("wid", "0")
            setMpvProperty("vo", "null")
        } catch (_: Throwable) {
        }
        detachEngine()
    }

    override fun onEngineAttached(engine: MpvEngine) {
        super.onEngineAttached(engine)
        engine.setProperty("volume", _volume.value.toString())
        engine.setProperty("mute", if (_isMuted.value) "yes" else "no")
    }

    override fun setVolume(volume: Int) {
        val newVol = volume.coerceIn(0, 100)
        _volume.value = newVol
        setMpvProperty("volume", newVol.toString())
    }

    public fun toggleMute() {
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        setMpvProperty("mute", if (nextMuted) "yes" else "no")
    }

    override suspend fun captureAmbientFrame(): AmbientFrame? {
        val inMemoryFrame = mpvRenderer.renderedFrame.value
        if (inMemoryFrame != null && inMemoryFrame.width > 0 && inMemoryFrame.height > 0) {
            val srcAwt = inMemoryFrame.toAwtImage()
            val thumbW = 64
            val thumbH = (thumbW.toFloat() * inMemoryFrame.height / inMemoryFrame.width).toInt().coerceAtLeast(16)
            val thumb = java.awt.image.BufferedImage(thumbW, thumbH, java.awt.image.BufferedImage.TYPE_INT_RGB)
            val g2d = thumb.createGraphics()
            try {
                g2d.setRenderingHint(
                    java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR,
                )
                g2d.drawImage(srcAwt, 0, 0, thumbW, thumbH, null)
            } finally {
                g2d.dispose()
            }
            val thumbBitmap = thumb.toComposeImageBitmap()
            return object : AmbientFrame {
                override val width: Int get() = thumb.width
                override val height: Int get() = thumb.height

                override fun getRgb(
                    x: Int,
                    y: Int,
                ): Int = thumb.getRGB(x, y)

                override fun toImageBitmap(): androidx.compose.ui.graphics.ImageBitmap = thumbBitmap

                override fun release() {}
            }
        }

        val path = tempAmbientFile.absolutePath
        val taken = executeMpvCommand("screenshot-to-file", path, "video")
        if (!taken || !tempAmbientFile.exists()) return null
        val img = ImageIO.read(tempAmbientFile) ?: return null
        if (img.width <= 0 || img.height <= 0) return null
        val imageBitmap = img.toComposeImageBitmap()
        return object : AmbientFrame {
            override val width: Int get() = img.width
            override val height: Int get() = img.height

            override fun getRgb(
                x: Int,
                y: Int,
            ): Int = img.getRGB(x, y)

            override fun toImageBitmap(): androidx.compose.ui.graphics.ImageBitmap = imageBitmap

            override fun release() {}
        }
    }

    internal override fun detachEngine() {
        detachRenderer()
        super.detachEngine()
    }

    override fun release() {
        detachRenderer()
        detachCanvas()
        super.release()
        runCatching { tempAmbientFile.delete() }.let { }
    }
}
