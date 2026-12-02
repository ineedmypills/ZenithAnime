package com.pilldev.zenith.feature.player.player.mpv

/** Rewrites the strength `#define` of tunable shaders. Shared by every platform's shader store. */
internal object ShaderPatcher {
    private val sharpening = Regex("""#define\s+SHARPENING\s+[\d.]+""")
    private val strength = Regex("""#define\s+STRENGTH\s+[\d.]+""")
    private val cropRatioRegex = Regex("""#define\s+CROP_RATIO\s+[\d.]+""")
    private val safeZoneRegex = Regex("""#define\s+SAFE_ZONE\s+[\d.]+""")
    private val exponentRegex = Regex("""#define\s+EXPONENT\s+[\d.]+""")

    fun isTunable(shaderName: String): Boolean =
        shaderName == "AMD_CAS" ||
            shaderName == "Anamorphic_Edge_Stretch" ||
            shaderName.contains("Deblur_DoG") ||
            shaderName.contains("Darken") ||
            shaderName.contains("Thin")

    /** Returns the patched source, or `null` when [shaderName] is not tunable. */
    fun patch(
        shaderName: String,
        content: String,
        strength: Float,
    ): String? =
        when {
            shaderName == "AMD_CAS" ->
                content.replace(sharpening, "#define SHARPENING ${round3((strength / 3.0f).coerceIn(0.0f, 1.0f))}")
            shaderName.contains("Deblur_DoG") -> content.replaceStrength(round3((strength * 0.4f).coerceIn(0.1f, 1.5f)))
            shaderName.contains("Darken") -> content.replaceStrength(round3(strength.coerceIn(0.5f, 3.0f)))
            shaderName.contains("Thin") -> content.replaceStrength(round3((strength * 0.4f).coerceIn(0.2f, 1.2f)))
            else -> null
        }

    fun patchAnamorphic(
        content: String,
        crop: Float,
        safeZone: Float,
        exponent: Float,
    ): String =
        content
            .replace(cropRatioRegex, "#define CROP_RATIO ${round3(crop.coerceIn(0.0f, 0.15f))}")
            .replace(safeZoneRegex, "#define SAFE_ZONE ${round3(safeZone.coerceIn(0.30f, 0.95f))}")
            .replace(exponentRegex, "#define EXPONENT ${round3(exponent.coerceIn(1.0f, 5.0f))}")

    private fun String.replaceStrength(value: Double): String = replace(strength, "#define STRENGTH $value")

    private fun round3(value: Float): Double = (value * 1000).toInt() / 1000.0
}
