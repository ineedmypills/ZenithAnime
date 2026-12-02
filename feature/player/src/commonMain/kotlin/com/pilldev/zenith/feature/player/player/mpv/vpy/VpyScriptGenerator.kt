package com.pilldev.zenith.feature.player.player.mpv.vpy

import com.pilldev.zenith.domain.model.InterpolationTargetFps
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.MvToolsPreset
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.RifeModel
import okio.FileSystem
import okio.Path

public object VpyScriptGenerator {
    public const val RIFE_MODEL_ANIME: Int = 3
    public const val RIFE_MODEL_V4_LITE: Int = 11
    public const val RIFE_MODEL_V4_6: Int = 23

    public fun generateRifeScript(config: RifeConfig): String =
        buildString {
            appendLine("import os")
            appendLine("import vapoursynth as vs")
            appendLine("core = vs.core")
            val customPlugins = config.customPluginsPath
            if (!customPlugins.isNullOrBlank()) {
                val safePluginPath = customPlugins.replace("\\", "/").replace("\"", "\\\"")
                appendLine("_plugin_path = \"$safePluginPath\"")
                appendLine("if os.path.isdir(_plugin_path):")
                appendLine("    for _f in sorted(os.listdir(_plugin_path)):")
                appendLine("        if _f.endswith(('.so', '.dll', '.dylib')):")
                appendLine("            try:")
                appendLine("                core.std.LoadPlugin(os.path.join(_plugin_path, _f))")
                appendLine("            except Exception:")
                appendLine("                pass")
                appendLine("elif os.path.isfile(_plugin_path):")
                appendLine("    core.std.LoadPlugin(_plugin_path)")
            }
            appendLine("clip = video_in")
            appendLine()
            appendLine("# Compute FPS from container_fps (mpv video_in has fps_num/den = 0)")
            appendLine("fps = float(globals().get('container_fps', 0) or 23.976)")
            appendLine("if abs(fps - 23.976) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=24000, fpsden=1001)")
            appendLine("elif abs(fps - 24.0) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=24, fpsden=1)")
            appendLine("elif abs(fps - 29.97) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=30000, fpsden=1001)")
            appendLine("elif abs(fps - 30.0) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=30, fpsden=1)")
            appendLine("elif abs(fps - 60.0) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=60, fpsden=1)")
            appendLine("else:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=int(round(fps * 1000)), fpsden=1000)")
            appendLine()
            appendLine("use_sc = False")
            if (config.sceneDetect) {
                appendLine("if hasattr(core, 'misc'):")
                appendLine("    clip = core.misc.SCDetect(clip, threshold=0.15)")
                appendLine("    use_sc = True")
            }
            appendLine()
            appendLine("clip = core.resize.Bicubic(clip, format=vs.RGBS, matrix_in_s=\"709\")")
            appendLine()
            val customModel = config.customModelPath
            val modelId =
                when (config.model) {
                    RifeModel.RIFE_V4_6 -> RIFE_MODEL_V4_6
                    RifeModel.RIFE_LITE -> RIFE_MODEL_V4_LITE
                    else -> RIFE_MODEL_ANIME
                }
            val supportsArbitraryTimestep = !customModel.isNullOrBlank() || modelId >= 9
            when {
                config.targetFps == InterpolationTargetFps.FPS_60 && supportsArbitraryTimestep -> {
                    appendLine("if abs(fps - 23.976) < 0.05 or abs(fps - 24.0) < 0.05:")
                    appendLine("    factor_num, factor_den = 5, 2")
                    appendLine("else:")
                    appendLine("    factor_num, factor_den = 2, 1")
                }
                else -> {
                    appendLine("factor_num, factor_den = 2, 1")
                }
            }
            appendLine()
            val uhdParam = if (config.scale < 1.0f) "True" else "clip.width >= 2560"
            val modelParam =
                if (!customModel.isNullOrBlank()) {
                    val safeModelPath = customModel.replace("\\", "/").replace("\"", "\\\"")
                    "model_path=\"$safeModelPath\""
                } else {
                    "model=$modelId"
                }
            appendLine("clip = core.rife.RIFE(clip, $modelParam, factor_num=factor_num, factor_den=factor_den, uhd=$uhdParam, sc=use_sc)")
            appendLine("clip = core.resize.Bicubic(clip, format=vs.YUV420P8, matrix_s=\"709\")")
            appendLine("clip.set_output()")
        }

    private data class MvParams(
        val pel: Int,
        val sharp: Int,
        val rfilter: Int,
        val blksize: Int,
        val overlap: Int,
        val search: Int,
    )

    public fun generateMvToolsScript(config: MvToolsConfig): String =
        buildString {
            appendLine("import vapoursynth as vs")
            appendLine("core = vs.core")
            appendLine("clip = video_in")
            appendLine()
            appendLine("# Compute FPS from container_fps (mpv video_in has fps_num/den = 0)")
            appendLine("fps = float(globals().get('container_fps', 0) or 23.976)")
            appendLine("if abs(fps - 23.976) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=24000, fpsden=1001)")
            appendLine("elif abs(fps - 24.0) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=24, fpsden=1)")
            appendLine("elif abs(fps - 29.97) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=30000, fpsden=1001)")
            appendLine("elif abs(fps - 30.0) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=30, fpsden=1)")
            appendLine("elif abs(fps - 60.0) < 0.05:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=60, fpsden=1)")
            appendLine("else:")
            appendLine("    clip = core.std.AssumeFPS(clip, fpsnum=int(round(fps * 1000)), fpsden=1000)")
            appendLine()
            val params = when (config.preset) {
                MvToolsPreset.BALANCED -> MvParams(pel = 2, sharp = 1, rfilter = 4, blksize = 16, overlap = 8, search = 3)
                MvToolsPreset.ANIME_SMOOTH -> MvParams(pel = 2, sharp = 2, rfilter = 2, blksize = 8, overlap = 4, search = 3)
                MvToolsPreset.MAX_SMOOTH -> MvParams(pel = 4, sharp = 2, rfilter = 4, blksize = 8, overlap = 4, search = 5)
            }
            appendLine("sup = core.mv.Super(clip, pel=${params.pel}, sharp=${params.sharp}, rfilter=${params.rfilter})")
            appendLine("bv = core.mv.Analyse(sup, isb=True, blksize=${params.blksize}, overlap=${params.overlap}, search=${params.search})")
            appendLine("fv = core.mv.Analyse(sup, isb=False, blksize=${params.blksize}, overlap=${params.overlap}, search=${params.search})")
            appendLine()
            when (config.targetFps) {
                InterpolationTargetFps.FPS_2X -> {
                    appendLine("target_num, target_den = int(clip.fps_num * 2), int(clip.fps_den)")
                }
                InterpolationTargetFps.FPS_60 -> {
                    appendLine("if abs(fps - 23.976) < 0.05 or abs(fps - 29.97) < 0.05:")
                    appendLine("    target_num, target_den = 60000, 1001")
                    appendLine("else:")
                    appendLine("    target_num, target_den = 60, 1")
                }
            }
            appendLine("clip = core.mv.FlowFPS(clip, sup, bv, fv, num=target_num, den=target_den, thscd1=${config.sceneChangeThreshold}, thscd2=130)")
            appendLine("clip.set_output()")
        }

    public fun writeScriptToDisk(
        scriptContent: String,
        fileSystem: FileSystem = FileSystem.SYSTEM,
        tempDir: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY,
        fileName: String = "zenith_interpolation.vpy",
    ): Path {
        val targetPath = tempDir / fileName
        fileSystem.write(targetPath) {
            writeUtf8(scriptContent)
        }
        return targetPath
    }
}
