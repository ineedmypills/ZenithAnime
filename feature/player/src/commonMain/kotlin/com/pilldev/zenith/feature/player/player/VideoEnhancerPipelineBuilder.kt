package com.pilldev.zenith.feature.player.player

public object VideoEnhancerPipelineBuilder {
    public fun mapQualitySuffix(gpuProfile: String): String =
        when (gpuProfile.trim()) {
            "Энергосбережение", "UL", "UltraLight" -> "UL"
            "Легко", "VL", "VeryLight" -> "VL"
            "Оптимально", "S", "Fast" -> "S"
            "Высокое", "M", "Medium" -> "M"
            "Максимум", "L", "HQ", "Ultra" -> "L"
            else -> "M"
        }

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
        if (presetType == "Выкл") {
            return buildPostOnly(krigBilateral, darken, thin, deblur, casSharpen, presetMode, anamorphicStretch)
        }

        val shaders = mutableListOf<String>()

        // 1. Chroma reconstruction (KrigBilateral 4:2:0 -> 4:4:4)
        if (krigBilateral) {
            shaders.add("KrigBilateral")
        }

        val q = mapQualitySuffix(presetMode)
        val isLightProfile = q == "UL" || q == "VL" || q == "S"

        // 2. Main Upscaler / Enhancer Engine
        when {
            presetType.startsWith("ArtCNN") || presetType.startsWith("C4F") || presetType == "Современное аниме (ArtCNN)" || presetType == "Современное аниме" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                val useC4f32 = when {
                    presetMode.contains("C4F32") || presetType.contains("C4F32") -> true
                    presetMode.contains("C4F16") || presetType.contains("C4F16") -> false
                    isMobilePlatform -> false
                    else -> q != "UL" && q != "VL"
                }
                if (useC4f32) {
                    shaders.add("Ani4Kv2_ArtCNN_C4F32_i2_CMP")
                } else {
                    shaders.add("Ani4Kv2_ArtCNN_C4F16_i2_CMP")
                }
                if (!is4kVideo) {
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                }
            }
            presetType == "Anime4K" || presetType == "Чёткость" || presetType == "Четкие контуры (Anime4K)" || presetType == "Mode A" || presetType == "Режим A (Восстановление)" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_$q")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                }
            }
            presetType == "Баланс" || presetType == "Мягкие контуры (Anime4K Soft)" || presetType == "Mode B" || presetType == "Режим B (Мягкое)" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_Soft_$q")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                }
            }
            presetType == "Очистка" || presetType == "Устранение шума (Denoise)" || presetType == "Mode C" || presetType == "Режим C (Шумоподавление)" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_Denoise_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                } else {
                    shaders.add("Anime4K_Denoise_Bilateral_Mode")
                }
            }
            presetType == "Чёткость+" || presetType == "Усиленная чёткость (A+A)" || presetType == "Mode A+A" || presetType == "Режим A+A" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_$q")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Restore_CNN_$q")
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                }
            }
            presetType == "Баланс+" || presetType == "Усиленный баланс (B+B)" || presetType == "Mode B+B" || presetType == "Режим B+B" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_Restore_CNN_Soft_$q")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Restore_CNN_Soft_$q")
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                }
            }
            presetType == "Восстановление" || presetType == "Реставрация классики (C+A)" || presetType == "Mode C+A" || presetType == "Режим C+A" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                if (!is4kVideo) {
                    shaders.add("Anime4K_Upscale_Denoise_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                    shaders.add("Anime4K_AutoDownscalePre_x4")
                    shaders.add("Anime4K_Restore_CNN_$q")
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                } else {
                    shaders.add("Anime4K_Restore_CNN_$q")
                }
            }
            presetType.startsWith("GAN") || presetType == "Anime4K GAN" || presetType == "Реставрация классики (GAN)" || presetType == "Реставрация GAN" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                val combinedMode = "$presetType $presetMode"
                val wantsHqGan = combinedMode.contains("Высокое") || combinedMode.contains("Максимум") || combinedMode.contains("HQ")
                if (combinedMode.contains("UUL")) {
                    shaders.add("Anime4K_Restore_GAN_UUL")
                } else if (combinedMode.contains("Upscale x4") || combinedMode.contains("x4")) {
                    shaders.add(if (wantsHqGan) "Anime4K_Upscale_GAN_x4_UUL" else "Anime4K_Upscale_GAN_x4_UL")
                } else if (combinedMode.contains("Upscale x3") || combinedMode.contains("x3")) {
                    shaders.add(if (wantsHqGan) "Anime4K_Upscale_GAN_x3_L" else "Anime4K_Upscale_GAN_x3_VL")
                } else if (combinedMode.contains("Upscale x2") || combinedMode.contains("x2")) {
                    shaders.add(if (wantsHqGan) "Anime4K_Upscale_GAN_x2_M" else "Anime4K_Upscale_GAN_x2_S")
                } else {
                    shaders.add("Anime4K_Restore_GAN_UL")
                }
                if (!is4kVideo && !combinedMode.contains("Upscale") && !combinedMode.contains("x2") && !combinedMode.contains("x3") && !combinedMode.contains("x4")) {
                    shaders.add("Anime4K_Upscale_CNN_x2_$q")
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                }
            }
            presetType == "RAVU" || presetType == "Энергосбережение (RAVU)" -> {
                shaders.add("RAVU_Lite_r3")
                if (!is4kVideo) {
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                }
            }
            presetType == "3D CGI" || presetType == "3D CGI Анимация" -> {
                shaders.add("Anime4K_Clamp_Highlights")
                shaders.add("Anime4K_3DGraphics_AA_Upscale_x2_US")
                if (!is4kVideo) {
                    shaders.add("Anime4K_AutoDownscalePre_x2")
                }
            }
            presetType == "CAS" || presetType == "Быстрая резкость (AMD CAS)" -> {
                if (!casSharpen) {
                    shaders.add("AMD_CAS")
                }
            }
        }

        // 3. Post-processing line filters
        if (darken) {
            shaders.add(
                when {
                    q == "UL" -> "Anime4K_Darken_VeryFast"
                    isLightProfile -> "Anime4K_Darken_Fast"
                    else -> "Anime4K_Darken_HQ"
                },
            )
        }
        if (thin) {
            shaders.add(
                when {
                    q == "UL" -> "Anime4K_Thin_VeryFast"
                    isLightProfile -> "Anime4K_Thin_Fast"
                    else -> "Anime4K_Thin_HQ"
                },
            )
        }
        if (deblur) {
            shaders.add("Anime4K_Deblur_DoG")
        }

        // 4. Adaptive post-sharpening (AMD FidelityFX CAS)
        if (casSharpen && !shaders.contains("AMD_CAS")) {
            shaders.add("AMD_CAS")
        }

        // 5. Anamorphic non-linear edge stretch
        if (anamorphicStretch && !shaders.contains("Anamorphic_Edge_Stretch")) {
            shaders.add("Anamorphic_Edge_Stretch")
        }

        return shaders
    }

    private fun buildPostOnly(
        krigBilateral: Boolean,
        darken: Boolean,
        thin: Boolean,
        deblur: Boolean,
        casSharpen: Boolean,
        presetMode: String,
        anamorphicStretch: Boolean = false,
    ): List<String> {
        val shaders = mutableListOf<String>()
        if (krigBilateral) shaders.add("KrigBilateral")
        val q = mapQualitySuffix(presetMode)
        val isLight = q == "UL" || q == "VL" || q == "S"
        if (darken) {
            shaders.add(
                when {
                    q == "UL" -> "Anime4K_Darken_VeryFast"
                    isLight -> "Anime4K_Darken_Fast"
                    else -> "Anime4K_Darken_HQ"
                },
            )
        }
        if (thin) {
            shaders.add(
                when {
                    q == "UL" -> "Anime4K_Thin_VeryFast"
                    isLight -> "Anime4K_Thin_Fast"
                    else -> "Anime4K_Thin_HQ"
                },
            )
        }
        if (deblur) shaders.add("Anime4K_Deblur_DoG")
        if (casSharpen) shaders.add("AMD_CAS")
        if (anamorphicStretch) shaders.add("Anamorphic_Edge_Stretch")
        return shaders
    }
}
