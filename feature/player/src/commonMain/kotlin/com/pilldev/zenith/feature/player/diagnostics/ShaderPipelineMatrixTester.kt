package com.pilldev.zenith.feature.player.diagnostics

import com.pilldev.zenith.domain.model.Anime4kPreset
import com.pilldev.zenith.domain.model.ArtCnnModel
import com.pilldev.zenith.domain.model.EnhancerEngine
import com.pilldev.zenith.domain.model.GanPreset
import com.pilldev.zenith.domain.model.GpuProfile
import com.pilldev.zenith.feature.player.player.VideoEnhancerPipelineBuilder

public data class MatrixTestResult(
    val totalCombinationsTested: Int,
    val successfulCombinations: Int,
    val failedCombinations: Int,
    val totalTimeNanos: Long,
    val logs: List<String>,
    val errors: List<String>,
)

public object ShaderPipelineMatrixTester {
    public fun testPipelineMatrix(
        availableShaderKeys: Set<String>,
        isMobilePlatform: Boolean,
    ): MatrixTestResult {
        val startNano = kotlin.time.TimeSource.Monotonic
            .markNow()
        val logs = mutableListOf<String>()
        val errors = mutableListOf<String>()
        var testedCount = 0
        var successCount = 0

        logs.add("=== 🚀 Запуск синтеза матрицы шейдерных пайплайнов (Платформа: ${if (isMobilePlatform) "Android/Mobile" else "Desktop/JVM"}) ===")

        // 1. Anime4K Presets x GPU Profiles
        for (preset in Anime4kPreset.entries) {
            for (gpu in GpuProfile.entries) {
                testedCount++
                val chain = VideoEnhancerPipelineBuilder.buildPipeline(
                    presetType = preset.rawId,
                    presetMode = gpu.rawId,
                    isMobilePlatform = isMobilePlatform,
                    is4kVideo = false,
                    krigBilateral = false,
                    darken = false,
                    thin = false,
                    deblur = false,
                    casSharpen = false,
                )
                val missing = chain.filter { it !in availableShaderKeys }
                if (missing.isNotEmpty()) {
                    val err = "❌ [Anime4K] Пресет: ${preset.name} (${preset.rawId}), Профиль: ${gpu.name} (${gpu.rawId}) -> Отсутствуют шейдеры: $missing"
                    errors.add(err)
                    logs.add(err)
                } else {
                    successCount++
                    logs.add("✅ [Anime4K] ${preset.rawId} | ${gpu.rawId} -> ${chain.size} шейдеров: [${chain.joinToString(", ")}]")
                }
            }
        }

        // 2. ArtCNN Models x GPU Profiles
        for (model in ArtCnnModel.entries) {
            for (gpu in GpuProfile.entries) {
                testedCount++
                val chain = VideoEnhancerPipelineBuilder.buildPipeline(
                    presetType = EnhancerEngine.ART_CNN.rawId,
                    presetMode = "${model.rawId} ${gpu.rawId}",
                    isMobilePlatform = isMobilePlatform,
                    is4kVideo = false,
                    krigBilateral = true,
                    darken = false,
                    thin = false,
                    deblur = false,
                    casSharpen = false,
                )
                val missing = chain.filter { it !in availableShaderKeys }
                if (missing.isNotEmpty()) {
                    val err = "❌ [ArtCNN] Модель: ${model.name} (${model.rawId}), Профиль: ${gpu.name} (${gpu.rawId}) -> Отсутствуют шейдеры: $missing"
                    errors.add(err)
                    logs.add(err)
                } else {
                    successCount++
                    logs.add("✅ [ArtCNN] ${model.rawId} | ${gpu.rawId} -> ${chain.size} шейдеров: [${chain.joinToString(", ")}]")
                }
            }
        }

        // 3. GAN Presets
        for (gan in GanPreset.entries) {
            testedCount++
            val chain = VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = EnhancerEngine.GAN.rawId,
                presetMode = gan.rawId,
                isMobilePlatform = isMobilePlatform,
                is4kVideo = false,
                krigBilateral = true,
                darken = false,
                thin = false,
                deblur = false,
                casSharpen = false,
            )
            val missing = chain.filter { it !in availableShaderKeys }
            if (missing.isNotEmpty()) {
                val err = "❌ [GAN] Пресет: ${gan.name} (${gan.rawId}) -> Отсутствуют шейдеры: $missing"
                errors.add(err)
                logs.add(err)
            } else {
                successCount++
                logs.add("✅ [GAN] ${gan.rawId} -> ${chain.size} шейдеров: [${chain.joinToString(", ")}]")
            }
        }

        // 4. Other Engines (RAVU, AMD_CAS, CGI_3D)
        val standaloneEngines = listOf(
            EnhancerEngine.RAVU.rawId,
            EnhancerEngine.AMD_CAS.rawId,
            EnhancerEngine.CGI_3D.rawId,
        )
        for (engine in standaloneEngines) {
            testedCount++
            val chain = VideoEnhancerPipelineBuilder.buildPipeline(
                presetType = engine,
                presetMode = GpuProfile.OPTIMAL.rawId,
                isMobilePlatform = isMobilePlatform,
                is4kVideo = false,
                krigBilateral = true,
                darken = false,
                thin = false,
                deblur = false,
                casSharpen = true,
            )
            val missing = chain.filter { it !in availableShaderKeys }
            if (missing.isNotEmpty()) {
                val err = "❌ [Engine: $engine] -> Отсутствуют шейдеры: $missing"
                errors.add(err)
                logs.add(err)
            } else {
                successCount++
                logs.add("✅ [Engine: $engine] -> ${chain.size} шейдеров: [${chain.joinToString(", ")}]")
            }
        }

        // 5. 4K Resolution Test & Post-processing Stack
        testedCount++
        val fullPostProcessingChain = VideoEnhancerPipelineBuilder.buildPipeline(
            presetType = Anime4kPreset.MODE_A.rawId,
            presetMode = GpuProfile.HIGH.rawId,
            isMobilePlatform = isMobilePlatform,
            is4kVideo = true,
            krigBilateral = true,
            darken = true,
            thin = true,
            deblur = true,
            casSharpen = true,
        )
        val missingPost = fullPostProcessingChain.filter { it !in availableShaderKeys }
        if (missingPost.isNotEmpty()) {
            val err = "❌ [Full Post-Processing 4K] -> Отсутствуют шейдеры: $missingPost"
            errors.add(err)
            logs.add(err)
        } else {
            successCount++
            logs.add("✅ [Full Post-Processing 4K] (Darken, Thin, Deblur, Krig, CAS) -> ${fullPostProcessingChain.size} шейдеров: [${fullPostProcessingChain.joinToString(", ")}]")
        }

        val elapsedNanos = startNano.elapsedNow().inWholeNanoseconds
        val elapsedMs = elapsedNanos / 1_000_000.0
        logs.add("=== 🏁 Итог тестирования матрицы: $successCount/$testedCount комбинаций успешно (${(elapsedMs * 100).toInt() / 100.0}ms) ===")

        return MatrixTestResult(
            totalCombinationsTested = testedCount,
            successfulCombinations = successCount,
            failedCombinations = testedCount - successCount,
            totalTimeNanos = elapsedNanos,
            logs = logs,
            errors = errors,
        )
    }
}
