package com.pilldev.zenith.feature.player.player

import com.pilldev.zenith.domain.model.Anime4kUltraPreset

public data class Anime4kPassSizes(
    val primary: String,
    val secondary: String,
)

public object VideoEnhancerPipelineBuilder {
    /**
     * Canonical bloc97/Anime4K v4.x two-stage pass sizes:
     * - Light / Power saving: S + S
     * - Optimal (Fast): M + S
     * - High: L + M
     * - Maximum (HQ): VL + M
     */
    public fun mapPassSizes(gpuProfile: String): Anime4kPassSizes =
        when (gpuProfile.trim()) {
            "Энергосбережение", "Легко", "S", "Small", "Light" -> Anime4kPassSizes(primary = "S", secondary = "S")
            "Оптимально", "Fast", "M", "Medium" -> Anime4kPassSizes(primary = "M", secondary = "S")
            "Высокое", "L", "Large" -> Anime4kPassSizes(primary = "L", secondary = "M")
            "Максимум", "HQ", "VL", "Ultra" -> Anime4kPassSizes(primary = "VL", secondary = "M")
            else -> Anime4kPassSizes(primary = "M", secondary = "S")
        }

    public fun mapQualitySuffix(gpuProfile: String): String = mapPassSizes(gpuProfile).primary

    public fun buildPipeline(
        presetType: String,
        presetMode: String = "Оптимально",
        isMobilePlatform: Boolean = false,
        is4kVideo: Boolean = false,
        krigBilateral: Boolean = false,
        darken: Boolean = false,
        thin: Boolean = false,
        deblur: Boolean = false,
        casSharpen: Boolean = false,
        isDirectMediaCodec: Boolean = false,
        anamorphicStretch: Boolean = false,
    ): List<String> {
        if (isDirectMediaCodec) {
            return emptyList()
        }
        if (presetType.equals("Выкл", ignoreCase = true) || presetType.equals("off", ignoreCase = true)) {
            return buildPostOnly(krigBilateral, casSharpen, anamorphicStretch)
        }

        val shaders = mutableListOf<String>()

        // 1. Chroma reconstruction (KrigBilateral 4:2:0 -> 4:4:4)
        if (krigBilateral) {
            shaders.add("KrigBilateral")
        }

        val passes = mapPassSizes(presetMode)
        val p1 = passes.primary
        val p2 = passes.secondary

        // 2. Main Upscaler / Enhancer Engine
        when {
            presetType.startsWith("Anime4K-Ultra", ignoreCase = true) -> {
                val preset =
                    if (presetType.equals("Anime4K-Ultra", ignoreCase = true)) {
                        Anime4kUltraPreset.fromRawId(presetMode)
                    } else {
                        Anime4kUltraPreset.entries.find {
                            it.rawId.equals(presetType, ignoreCase = true) ||
                                it.shaderKey.equals(presetType, ignoreCase = true)
                        } ?: Anime4kUltraPreset.fromRawId(presetMode)
                    }
                shaders.add(preset.shaderKey)
            }
            presetType.startsWith("ArtCNN", ignoreCase = true) ||
                presetType.startsWith("C4F", ignoreCase = true) ||
                presetType == "Современное аниме (ArtCNN)" ||
                presetType == "Современное аниме" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                val useC4f32 =
                    when {
                        presetMode.contains("C4F32") || presetType.contains("C4F32") -> true
                        presetMode.contains("C4F16") || presetType.contains("C4F16") -> false
                        isMobilePlatform -> false
                        else -> p1 == "L" || p1 == "VL"
                    }
                shaders.add(if (useC4f32) "Ani4Kv2_ArtCNN_C4F32_i2_CMP" else "Ani4Kv2_ArtCNN_C4F16_i2_CMP")
                if (!is4kVideo) {
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                }
            }
            presetType == "Anime4K" ||
                presetType == "Чёткость" ||
                presetType == "Четкие контуры (Anime4K)" ||
                presetType == "Mode A" ||
                presetType == "Режим A (Восстановление)" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_$p1")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$p1")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Upscale_CNN_x2_$p2")
                }
            }
            presetType == "Баланс" ||
                presetType == "Мягкие контуры (Anime4K Soft)" ||
                presetType == "Mode B" ||
                presetType == "Режим B (Мягкое)" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_Soft_$p1")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$p1")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Upscale_CNN_x2_$p2")
                }
            }
            presetType == "Очистка" ||
                presetType == "Устранение шума (Denoise)" ||
                presetType == "Mode C" ||
                presetType == "Режим C (Шумоподавление)" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_Denoise_CNN_x2_$p1")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Upscale_CNN_x2_$p2")
                } else {
                    shaders.add("Anime4K_Denoise_Bilateral_Mode")
                }
            }
            presetType == "Чёткость+" ||
                presetType == "Усиленная чёткость (A+A)" ||
                presetType == "Mode A+A" ||
                presetType == "Режим A+A" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_$p1")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$p1")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Restore_CNN_$p2")
                    shaders.add("Anime4K_Upscale_CNN_x2_$p2")
                }
            }
            presetType == "Баланс+" ||
                presetType == "Усиленный баланс (B+B)" ||
                presetType == "Mode B+B" ||
                presetType == "Режим B+B" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_Soft_$p1")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$p1")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Restore_CNN_Soft_$p2")
                    shaders.add("Anime4K_Upscale_CNN_x2_$p2")
                }
            }
            presetType == "Восстановление" ||
                presetType == "Реставрация классики (C+A)" ||
                presetType == "Mode C+A" ||
                presetType == "Режим C+A" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_Denoise_CNN_x2_$p1")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Restore_CNN_$p2")
                    shaders.add("Anime4K_Upscale_CNN_x2_$p2")
                } else {
                    shaders.add("Anime4K_Restore_CNN_$p1")
                }
            }
            presetType.equals("RAVU", ignoreCase = true) || presetType == "Энергосбережение (RAVU)" -> {
                shaders.add("RAVU_Lite_r3")
                if (!is4kVideo) {
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                }
            }
        }

        // 3. Adaptive post-sharpening (AMD FidelityFX CAS)
        if (casSharpen && !shaders.contains("AMD_CAS")) {
            shaders.add("AMD_CAS")
        }

        // 4. Anamorphic non-linear edge stretch
        if (anamorphicStretch && !shaders.contains("Anamorphic_Edge_Stretch")) {
            shaders.add("Anamorphic_Edge_Stretch")
        }

        return shaders
    }

    private fun buildPostOnly(
        krigBilateral: Boolean,
        casSharpen: Boolean,
        anamorphicStretch: Boolean = false,
    ): List<String> {
        val shaders = mutableListOf<String>()
        if (krigBilateral) shaders.add("KrigBilateral")
        if (casSharpen) shaders.add("AMD_CAS")
        if (anamorphicStretch) shaders.add("Anamorphic_Edge_Stretch")
        return shaders
    }
}
