package com.pilldev.zenith.feature.player.player.mpv.vpy

import com.pilldev.zenith.domain.model.InterpolationTargetFps
import com.pilldev.zenith.domain.model.MvToolsConfig
import com.pilldev.zenith.domain.model.MvToolsPreset
import com.pilldev.zenith.domain.model.RifeConfig
import com.pilldev.zenith.domain.model.RifeModel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VpyScriptGeneratorTest {
    @Test
    fun rife_generatesValidVpyScriptWithRealModelIdAndUhdFlag() {
        val config = RifeConfig(
            model = RifeModel.RIFE_V4_6,
            sceneDetect = true,
            scale = 1.0f,
            targetFps = InterpolationTargetFps.FPS_2X,
        )
        val script = VpyScriptGenerator.generateRifeScript(config)
        assertTrue(script.contains("import vapoursynth as vs"))
        assertTrue(script.contains("core.std.AssumeFPS(clip, fpsnum=24000, fpsden=1001)"))
        assertTrue(script.contains("core.misc.SCDetect(clip, threshold=0.15)"))
        assertTrue(script.contains("core.resize.Bicubic(clip, format=vs.RGBS, matrix_in_s=\"709\")"))
        assertTrue(
            script.contains(
                "core.rife.RIFE(clip, model=23, factor_num=factor_num, factor_den=factor_den, uhd=clip.width >= 2560, sc=use_sc)",
            ),
        )
        assertFalse(script.contains("scale="), "VapourSynth-RIFE-ncnn-Vulkan uses uhd= bool, not scale= float")
        assertTrue(script.contains("core.resize.Bicubic(clip, format=vs.YUV420P8, matrix_s=\"709\")"))
    }

    @Test
    fun rife_mapsAnimeAndLiteModelsAndGuardsFractionalFactorOnLegacyModel() {
        val anime60 = VpyScriptGenerator.generateRifeScript(
            RifeConfig(model = RifeModel.RIFE_ANIME, targetFps = InterpolationTargetFps.FPS_60),
        )
        assertTrue(anime60.contains("model=3"))
        assertTrue(anime60.contains("factor_num, factor_den = 2, 1"), "model < 9 only supports integer 2x factor")

        val lite60 = VpyScriptGenerator.generateRifeScript(
            RifeConfig(model = RifeModel.RIFE_LITE, targetFps = InterpolationTargetFps.FPS_60),
        )
        assertTrue(lite60.contains("model=11"))
        assertTrue(lite60.contains("factor_num, factor_den = 5, 2"))
    }

    @Test
    fun rife_enablesUhdWhenHalfScaleConfigured() {
        val halfScale = VpyScriptGenerator.generateRifeScript(
            RifeConfig(model = RifeModel.RIFE_V4_6, scale = 0.5f),
        )
        assertTrue(halfScale.contains("uhd=True"))
    }

    @Test
    fun rife_supportsCustomPluginsFileAndDirectory() {
        val config = RifeConfig(
            customPluginsPath = "/opt/vapoursynth/plugins",
        )
        val script = VpyScriptGenerator.generateRifeScript(config)
        assertTrue(script.contains("_plugin_path = \"/opt/vapoursynth/plugins\""))
        assertTrue(script.contains("os.path.isdir(_plugin_path)"))
        assertTrue(script.contains("core.std.LoadPlugin(os.path.join(_plugin_path, _f))"))
    }

    @Test
    fun rife_supportsCustomModelPath() {
        val config = RifeConfig(
            customModelPath = "/home/user/models/rife-v4.6",
            targetFps = InterpolationTargetFps.FPS_60,
        )
        val script = VpyScriptGenerator.generateRifeScript(config)
        assertTrue(script.contains("model_path=\"/home/user/models/rife-v4.6\""))
        assertTrue(script.contains("factor_num, factor_den = 5, 2"))
    }

    @Test
    fun mvTools_generatesValidVpyScriptWithPresets() {
        val config = MvToolsConfig(
            preset = MvToolsPreset.ANIME_SMOOTH,
            targetFps = InterpolationTargetFps.FPS_60,
            sceneChangeThreshold = 140,
        )
        val script = VpyScriptGenerator.generateMvToolsScript(config)
        assertTrue(script.contains("core.mv.Super(clip, pel=2, sharp=2, rfilter=2)"))
        assertTrue(script.contains("core.mv.Analyse(sup, isb=True, blksize=8, overlap=4, search=3)"))
        assertTrue(script.contains("core.mv.FlowFPS(clip, sup, bv, fv, num=target_num, den=target_den, thscd1=140, thscd2=130)"))
    }
}
