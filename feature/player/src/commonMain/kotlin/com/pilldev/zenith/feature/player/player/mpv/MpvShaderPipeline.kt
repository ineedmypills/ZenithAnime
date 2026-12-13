package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.model.ShaderAvailability
import com.pilldev.zenith.domain.model.ShaderUnavailabilityReason
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Applies the GLSL shader chain to an engine: strict compatibility policy check, path resolution off
 * the caller thread, duplicate suppression, and preservation of user video geometry across shader reload.
 */
internal class MpvShaderPipeline(
    private val platform: MpvPlatform,
    private val library: ShaderLibrary,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val onBlockedChanged: (Boolean) -> Unit,
    private val onActiveChanged: (List<String>) -> Unit,
    private val onConflictChanged: (ShaderAvailability?) -> Unit = {},
) {
    private var job: Job? = null
    private var appliedKey: String? = null

    /** Forget what was applied (new engine or engine torn down). */
    fun reset() {
        job?.cancel()
        appliedKey = null
        onConflictChanged(null)
    }

    fun apply(
        engine: MpvEngine,
        shaders: List<String>,
        strength: Float,
        videoWidth: Int,
        videoHeight: Int,
        extraParamsKey: String = "",
        activeVo: String? = null,
    ) {
        val availability =
            if (shaders.isEmpty()) {
                ShaderAvailability.AVAILABLE
            } else {
                platform.checkShaderPipeline(shaders, videoWidth, videoHeight, activeVo)
            }
        val blocked = !availability.isAvailable
        onBlockedChanged(blocked)
        onConflictChanged(if (blocked) availability else null)

        val effective = if (blocked) emptyList() else shaders
        val key = "$strength|$extraParamsKey|$blocked|${effective.joinToString("|")}"
        if (key == appliedKey) return
        appliedKey = key

        job?.cancel()
        job =
            scope.launch(ioDispatcher) {
                val resolvedPairs = effective.map { it to library.resolve(it, strength)?.replace('\\', '/') }
                val missingShaders = resolvedPairs.filter { it.second == null }.map { it.first }
                if (effective.isNotEmpty() && missingShaders.isNotEmpty()) {
                    clearShadersOnEngine(engine)
                    appliedKey = null
                    onBlockedChanged(true)
                    onConflictChanged(ShaderAvailability.unavailable(ShaderUnavailabilityReason.SHADER_FILE_MISSING))
                    onActiveChanged(emptyList())
                    return@launch
                }
                val paths = resolvedPairs.mapNotNull { it.second }
                val ok =
                    preservingGeometry(engine) {
                        applyShadersToEngine(engine, paths)
                    }
                if (ok) {
                    onActiveChanged(effective)
                } else {
                    clearShadersOnEngine(engine)
                    appliedKey = null
                    onBlockedChanged(true)
                    onConflictChanged(ShaderAvailability.unavailable(ShaderUnavailabilityReason.MPV_APPLY_FAILED))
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
            runCatching { engine.setProperty(name, value) }.let { }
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
