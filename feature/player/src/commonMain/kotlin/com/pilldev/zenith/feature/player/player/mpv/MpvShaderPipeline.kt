package com.pilldev.zenith.feature.player.player.mpv

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Applies the GLSL shader chain to an engine: policy check, path resolution off the caller thread,
 * duplicate suppression, and preservation of user video geometry across the shader reload.
 */
internal class MpvShaderPipeline(
    private val platform: MpvPlatform,
    private val library: ShaderLibrary,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val onBlockedChanged: (Boolean) -> Unit,
    private val onActiveChanged: (List<String>) -> Unit,
) {
    private var job: Job? = null
    private var appliedKey: String? = null

    /** Forget what was applied (new engine or engine torn down). */
    fun reset() {
        job?.cancel()
        appliedKey = null
    }

    fun apply(
        engine: MpvEngine,
        shaders: List<String>,
        strength: Float,
        videoWidth: Int,
        videoHeight: Int,
        extraParamsKey: String = "",
    ) {
        val blocked = platform.isShaderPipelineBlocked(shaders, videoWidth, videoHeight)
        onBlockedChanged(blocked)
        val effective = if (blocked) emptyList() else shaders
        val key = "$strength|$extraParamsKey|${effective.joinToString("|")}"
        if (key == appliedKey) return
        appliedKey = key

        job?.cancel()
        job =
            scope.launch(ioDispatcher) {
                val paths = effective.mapNotNull { library.resolve(it, strength)?.replace('\\', '/') }
                val ok =
                    preservingGeometry(engine) {
                        applyShadersToEngine(engine, paths)
                    }
                if (ok) {
                    onActiveChanged(effective)
                } else {
                    clearShadersOnEngine(engine)
                    appliedKey = null
                    onActiveChanged(emptyList())
                }
            }
    }

    private fun applyShadersToEngine(
        engine: MpvEngine,
        paths: List<String>,
    ): Boolean {
        if (paths.isEmpty()) {
            return clearShadersOnEngine(engine)
        }
        engine.command("change-list", "glsl-shaders", "clr", "")
        var appendedCount = 0
        for (path in paths) {
            if (engine.command("change-list", "glsl-shaders", "append", path).isRight()) {
                appendedCount++
            }
        }
        return if (appendedCount == paths.size) {
            true
        } else {
            engine.setProperty("glsl-shaders", paths.joinToString(platform.pathListSeparator.toString())).isRight()
        }
    }

    private fun clearShadersOnEngine(engine: MpvEngine): Boolean {
        engine.command("change-list", "glsl-shaders", "clr", "")
        return engine.setProperty("glsl-shaders", "").isRight()
    }

    private inline fun preservingGeometry(
        engine: MpvEngine,
        block: () -> Boolean,
    ): Boolean {
        val saved =
            GEOMETRY_PROPERTIES.mapNotNull { name ->
                runCatching {
                    engine
                        .getProperty(name)
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?.let { name to it }
                }.getOrNull()
            }
        val result = block()
        saved.forEach { (name, value) ->
            runCatching { engine.setProperty(name, value) }
        }
        return result
    }

    private companion object {
        val GEOMETRY_PROPERTIES =
            listOf(
                "video-zoom", "video-pan-x", "video-pan-y", "video-align-x", "video-align-y", "video-unscaled", "panscan",
                "brightness", "contrast", "saturation", "gamma", "hue",
            )
    }
}
