package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.MpvTemporalConfig
import com.pilldev.zenith.domain.model.MpvTemporalTscale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MpvOptionsTest {
    @Test
    fun hwdec_mapsValuesAppropriately() {
        assertEquals("no", MpvOptions.hwdec("SW", isMobile = false))
        assertEquals("no", MpvOptions.hwdec("Программный", isMobile = true))
        assertEquals("auto-copy", MpvOptions.hwdec("HW+", isMobile = false))
        assertEquals("auto-copy", MpvOptions.hwdec("Аппаратный+", isMobile = true))
        assertEquals("mediacodec-copy", MpvOptions.hwdec("mediacodec-copy", isMobile = true))
        assertEquals("d3d11va", MpvOptions.hwdec("d3d11va", isMobile = false))
        assertEquals("auto-safe", MpvOptions.hwdec("unknown_type", isMobile = false))
    }

    @Test
    fun headers_extractsUserAgentReferrerAndExtraFields() {
        val raw =
            mapOf(
                "User-Agent" to "Custom/1.0",
                "Referer" to "https://example.com/anime",
                "X-Custom-Token" to "secret123",
            )
        val parsed = MpvOptions.headers(raw)
        assertEquals("Custom/1.0", parsed.userAgent)
        assertEquals("https://example.com/anime", parsed.referrer)
        assertEquals(listOf("X-Custom-Token: secret123"), parsed.extra)

        val fallback = MpvOptions.headers(emptyMap())
        assertEquals(MpvOptions.DEFAULT_USER_AGENT, fallback.userAgent)
        assertEquals(null, fallback.referrer)
        assertTrue(fallback.extra.isEmpty())
    }

    @Test
    fun scaling_generatesLanczosPairWhenHighQuality() {
        val options = MpvOptions.scaling(true).toMap()
        assertEquals("ewa_lanczossharp", options["scale"])
        assertEquals("ewa_lanczos", options["cscale"])

        val std = MpvOptions.scaling(false).toMap()
        assertEquals("spline36", std["scale"])
        assertEquals("spline36", std["cscale"])
    }

    @Test
    fun interpolation_mpvTemporalModesAndClamp() {
        val oversample = MpvOptions
            .interpolation(
                engine = InterpolationEngine.MPV_TEMPORAL,
                config = MpvTemporalConfig(tscale = MpvTemporalTscale.OVERSAMPLE, tscaleClamp = false, tscaleAntiring = 0.5f),
            ).toMap()
        assertEquals("display-resample", oversample["video-sync"])
        assertEquals("yes", oversample["interpolation"])
        assertEquals("oversample", oversample["tscale"])
        assertEquals("0.0", oversample["tscale-clamp"])
        assertEquals("0.5", oversample["tscale-antiring"])
        assertEquals("0.01", oversample["interpolation-threshold"])
        assertEquals("yes", oversample["interpolation-preserve"])
        assertEquals("1.0", oversample["tscale-blur"])
        assertEquals("0.0", oversample["tscale-radius"])
        assertEquals("", oversample["vf"])

        val sphinx = MpvOptions
            .interpolation(
                engine = InterpolationEngine.MPV_TEMPORAL,
                config = MpvTemporalConfig(tscale = MpvTemporalTscale.SPHINX, tscaleClamp = true),
            ).toMap()
        assertEquals("display-resample", sphinx["video-sync"])
        assertEquals("yes", sphinx["interpolation"])
        assertEquals("sphinx", sphinx["tscale"])
        assertEquals("0.6991556596428412", sphinx["tscale-blur"])
        assertEquals("1.0", sphinx["tscale-radius"])
        assertEquals("1.0", sphinx["tscale-clamp"])

        val mitchell = MpvOptions
            .interpolation(
                engine = InterpolationEngine.MPV_TEMPORAL,
                config = MpvTemporalConfig(tscale = MpvTemporalTscale.MITCHELL),
            ).toMap()
        assertEquals("mitchell", mitchell["tscale"])
        assertEquals("1.0", mitchell["tscale-clamp"])
        assertEquals("1.0", mitchell["tscale-blur"])
        assertEquals("2.0", mitchell["tscale-radius"])

        val linear = MpvOptions
            .interpolation(
                engine = InterpolationEngine.MPV_TEMPORAL,
                config = MpvTemporalConfig(tscale = MpvTemporalTscale.LINEAR, tscaleClamp = false),
            ).toMap()
        assertEquals("linear", linear["tscale"])
        assertEquals("0.0", linear["tscale-clamp"])
        assertEquals("1.0", linear["tscale-blur"])
        assertEquals("1.0", linear["tscale-radius"])

        val catmullRom = MpvOptions
            .interpolation(
                engine = InterpolationEngine.MPV_TEMPORAL,
                config = MpvTemporalConfig(tscale = MpvTemporalTscale.CATMULL_ROM),
            ).toMap()
        assertEquals("catmull_rom", catmullRom["tscale"])
        assertEquals("2.0", catmullRom["tscale-radius"])

        val disabled = MpvOptions.interpolation(engine = InterpolationEngine.OFF).toMap()
        assertEquals("audio", disabled["video-sync"])
        assertEquals("no", disabled["interpolation"])
        assertEquals("mitchell", disabled["tscale"])
        assertEquals("0.0", disabled["tscale-clamp"])
        assertEquals("1.0", disabled["tscale-blur"])
        assertEquals("2.0", disabled["tscale-radius"])
        assertEquals("", disabled["vf"])
    }

    @Test
    fun interpolation_vapoursynthEnginesFormatVfOption() {
        val mvTools = MpvOptions
            .interpolation(
                engine = InterpolationEngine.MOTION_OPTICAL_FLOW,
                vpyScriptPath = "/tmp/zenith_interp.vpy",
            ).toMap()
        assertEquals("audio", mvTools["video-sync"])
        assertEquals("no", mvTools["interpolation"])
        assertEquals("vapoursynth=file=\"/tmp/zenith_interp.vpy\":buffered-frames=4:concurrent-frames=2", mvTools["vf"])

        val rifeWindows = MpvOptions
            .interpolation(
                engine = InterpolationEngine.AI_RIFE,
                vpyScriptPath = "C:\\Users\\zenith\\interp.vpy",
            ).toMap()
        assertEquals("vapoursynth=file=\"C:/Users/zenith/interp.vpy\":buffered-frames=4:concurrent-frames=2", rifeWindows["vf"])

        val emptyScript = MpvOptions
            .interpolation(
                engine = InterpolationEngine.AI_RIFE,
                vpyScriptPath = null,
            ).toMap()
        assertEquals("", emptyScript["vf"])
    }

    @Test
    fun antiRinging_togglesStrength() {
        val on = MpvOptions.antiRinging(true).toMap()
        assertEquals("0.7", on["scale-antiring"])
        assertEquals("0.7", on["cscale-antiring"])

        val off = MpvOptions.antiRinging(false).toMap()
        assertEquals("0.0", off["scale-antiring"])
    }

    @Test
    fun color_setsAllComponents() {
        val color = MpvOptions
            .color(
                brightness = 5,
                saturation = 10,
                contrast = -5,
                gamma = 2,
                hue = 1,
                sharpness = 3,
                isGpuNext = false,
            ).toMap()

        assertEquals("5", color["brightness"])
        assertEquals("10", color["saturation"])
        assertEquals("-5", color["contrast"])
        assertEquals("2", color["gamma"])
        assertEquals("1", color["hue"])
        assertEquals("3", color["sharpen"])

        val resetSharpen = MpvOptions
            .color(
                brightness = 0,
                saturation = 0,
                contrast = 0,
                gamma = 0,
                hue = 0,
                sharpness = 0,
                isGpuNext = false,
            ).toMap()
        assertEquals("0", resetSharpen["sharpen"], "sharpen=0 must be emitted so non-zero kernel resets cleanly")

        val gpuNextColor = MpvOptions
            .color(
                brightness = 5,
                saturation = 10,
                contrast = -5,
                gamma = 2,
                hue = 1,
                sharpness = 3,
                isGpuNext = true,
            ).toMap()
        assertEquals(null, gpuNextColor["sharpen"])
    }

    @Test
    fun hdrParams_computesTargetPeakAndContrastRecovery() {
        val defaults = MpvOptions.hdrParams(hdrExposure = 1.0f, hdrContrast = 1.0f).toMap()
        assertEquals("203", defaults["target-peak"])
        assertEquals("0.0", defaults["hdr-contrast-recovery"])

        val boosted = MpvOptions.hdrParams(hdrExposure = 1.5f, hdrContrast = 1.25f).toMap()
        assertEquals("135", boosted["target-peak"])
        assertEquals("0.5", boosted["hdr-contrast-recovery"])
    }

    @Test
    fun deband_presetsAndLevels() {
        val disabled = MpvOptions.deband(enabled = false).toMap()
        assertEquals("no", disabled["deband"])

        val light = MpvOptions.deband(enabled = true, preset = "light").toMap()
        assertEquals("yes", light["deband"])
        assertEquals("1", light["deband-iterations"])
        assertEquals("32", light["deband-threshold"])
        assertEquals("16", light["deband-range"])
        assertEquals("16", light["deband-grain"])

        val medium = MpvOptions.deband(enabled = true, preset = "medium").toMap()
        assertEquals("yes", medium["deband"])
        assertEquals("2", medium["deband-iterations"])
        assertEquals("48", medium["deband-threshold"])
        assertEquals("16", medium["deband-range"])
        assertEquals("32", medium["deband-grain"])

        val strong = MpvOptions.deband(enabled = true, preset = "strong").toMap()
        assertEquals("yes", strong["deband"])
        assertEquals("3", strong["deband-iterations"])
        assertEquals("64", strong["deband-threshold"])
        assertEquals("20", strong["deband-range"])
        assertEquals("48", strong["deband-grain"])

        val russianAlias = MpvOptions.deband(enabled = true, preset = "агрессивный").toMap()
        assertEquals("yes", russianAlias["deband"])
        assertEquals("3", russianAlias["deband-iterations"])
    }

    @Test
    fun toneMapping_algorithms() {
        val auto = MpvOptions.toneMapping("auto").toMap()
        assertEquals("auto", auto["tone-mapping"])
        assertEquals("yes", auto["hdr-compute-peak"])

        val spline = MpvOptions.toneMapping("spline").toMap()
        assertEquals("spline", spline["tone-mapping"])

        val bt2446a = MpvOptions.toneMapping("bt.2446a").toMap()
        assertEquals("bt.2446a", bt2446a["tone-mapping"])

        val bt2446aAlt = MpvOptions.toneMapping("bt2446a").toMap()
        assertEquals("bt.2446a", bt2446aAlt["tone-mapping"])

        val mobius = MpvOptions.toneMapping("mobius").toMap()
        assertEquals("mobius", mobius["tone-mapping"])

        val reinhard = MpvOptions.toneMapping("reinhard").toMap()
        assertEquals("reinhard", reinhard["tone-mapping"])

        val fallback = MpvOptions.toneMapping("unknown").toMap()
        assertEquals("auto", fallback["tone-mapping"])
    }
}
