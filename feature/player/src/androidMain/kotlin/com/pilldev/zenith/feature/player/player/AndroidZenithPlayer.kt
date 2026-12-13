package com.pilldev.zenith.feature.player.player

import android.content.Context
import android.view.Surface
import androidx.compose.ui.graphics.asImageBitmap
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.mpv.AndroidMpvEngine
import com.pilldev.zenith.feature.player.player.mpv.AndroidMpvPlatform
import com.pilldev.zenith.feature.player.player.mpv.MpvShaderLibrary
import com.pilldev.zenith.feature.player.player.mpv.ShaderLibrary
import `is`.xyz.mpv.MPV
import okio.Path.Companion.toPath

public open class AndroidZenithPlayer internal constructor(
    private val context: Context,
    private val appDispatchers: AppDispatchers,
    private val playerSettings: PlayerSettingsRepository,
    platform: AndroidMpvPlatform,
    shaderLibrary: ShaderLibrary,
) : MpvZenithPlayer(
        appDispatchers = appDispatchers,
        playerSettings = playerSettings,
        platform = platform,
        shaderLibrary = shaderLibrary,
    ) {
    public constructor(
        context: Context,
        appDispatchers: AppDispatchers,
        playerSettings: PlayerSettingsRepository,
    ) : this(
        context = context,
        appDispatchers = appDispatchers,
        playerSettings = playerSettings,
        platform = AndroidMpvPlatform(context, playerSettings),
        shaderLibrary =
            MpvShaderLibrary(
                targetDir = context.filesDir.absolutePath.toPath() / "shaders",
                playerSettings = playerSettings,
                sourceProvider = { fileName ->
                    runCatching {
                        AndroidZenithPlayer::class.java.classLoader
                            ?.getResourceAsStream("shaders/$fileName")
                            ?.bufferedReader()
                            ?.use { it.readText() }
                            ?: context.assets
                                .open("shaders/$fileName")
                                .bufferedReader()
                                .use { it.readText() }
                    }.getOrNull()
                },
                isMobile = true,
            ),
    )

    private var androidEngine: AndroidMpvEngine? = null
    private var currentSurface: Surface? = null

    init {
        MpvNativeLoader.loadLibraries()
        initAndroidEngine()
    }

    private fun initAndroidEngine() {
        val mpv = MPV(context.applicationContext)
        for ((name, value) in initialOptions()) {
            mpv.setOptionString(name, value)
        }
        val engine = AndroidMpvEngine(mpv, context.applicationContext)
        androidEngine = engine
        attachEngine(engine)
        currentSurface?.let { surface ->
            if (surface.isValid) {
                engine.attachSurface(surface)
            }
        }
    }

    override fun recreateEngineForBackendChange() {
        if (isReleased) return
        detachEngine()
        androidEngine = null
        initAndroidEngine()
    }

    public fun attachSurface(surface: Surface) {
        currentSurface = surface
        if (!isReleased) {
            androidEngine?.attachSurface(surface)
        }
    }

    public fun detachSurface() {
        currentSurface = null
        if (!isReleased) {
            androidEngine?.detachSurface()
        }
    }

    override suspend fun captureAmbientFrame(): AmbientFrame? {
        setThermalThrottled(ThermalMonitor.shouldThrottleAnime4K(ThermalMonitor.getHeadroom(context)))
        val bitmap = androidEngine?.mpv?.grabThumbnail(64) ?: return null
        if (bitmap.width <= 0 || bitmap.height <= 0) {
            return null
        }

        val imageBitmap = bitmap.asImageBitmap()
        return object : AmbientFrame {
            override val width: Int get() = bitmap.width
            override val height: Int get() = bitmap.height

            override fun getRgb(
                x: Int,
                y: Int
            ): Int = if (!bitmap.isRecycled) bitmap.getPixel(x, y) else 0

            override fun toImageBitmap(): androidx.compose.ui.graphics.ImageBitmap = imageBitmap

            override fun release() {}
        }
    }

    override fun release() {
        super.release()
        androidEngine = null
    }
}
