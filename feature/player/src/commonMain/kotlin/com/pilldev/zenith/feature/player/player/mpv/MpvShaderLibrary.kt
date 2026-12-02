package com.pilldev.zenith.feature.player.player.mpv

import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

public fun interface ShaderSourceProvider {
    public fun readShader(fileName: String): String?
}

public class MpvShaderLibrary(
    private val targetDir: Path,
    private val sourceProvider: ShaderSourceProvider,
    private val isMobile: Boolean = false,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    private val playerSettings: PlayerSettingsRepository? = null,
) : ShaderLibrary {
    private val shadersMap: MutableMap<String, String> = mutableMapOf()

    init {
        extractShaders()
    }

    override val names: List<String>
        get() = shadersMap.keys.toList()

    override fun getShaderMap(): Map<String, String> = shadersMap

    override fun resolve(
        name: String,
        strength: Float,
    ): String? {
        val originalPath = shadersMap[name] ?: return null
        val originalFilePath = originalPath.toPath()
        if (!fileSystem.exists(originalFilePath)) {
            co.touchlab.kermit.Logger
                .withTag("MpvShaderLibrary")
                .e { "Original shader file does not exist: $originalPath" }
            return null
        }

        if (!ShaderPatcher.isTunable(name)) {
            return originalPath.replace('\\', '/')
        }

        val parentDir = originalFilePath.parent ?: return null
        val appliedFilePath = parentDir / "${name}_applied.glsl"
        val tmpFilePath = parentDir / "${name}_applied.glsl.tmp"

        return try {
            val content = fileSystem.read(originalFilePath) { readUtf8() }
            val modifiedContent =
                if (name == "Anamorphic_Edge_Stretch") {
                    val crop = playerSettings?.anamorphicCrop?.value ?: 0.04f
                    val safeZone = playerSettings?.anamorphicSafeZone?.value ?: 0.70f
                    val exp = playerSettings?.anamorphicExponent?.value ?: 2.0f
                    ShaderPatcher.patchAnamorphic(content, crop, safeZone, exp)
                } else {
                    ShaderPatcher.patch(name, content, strength) ?: content
                }
            fileSystem.write(tmpFilePath) { writeUtf8(modifiedContent) }
            runCatching { fileSystem.delete(appliedFilePath) }
            fileSystem.atomicMove(tmpFilePath, appliedFilePath)
            appliedFilePath.toString().replace('\\', '/')
        } catch (e: Exception) {
            co.touchlab.kermit.Logger
                .withTag("MpvShaderLibrary")
                .e(e) { "Failed to patch shader $name" }
            originalPath.replace('\\', '/')
        }
    }

    private fun extractShaders() {
        try {
            fileSystem.createDirectories(targetDir)
            for (fileName in KNOWN_SHADERS) {
                val key = fileName.substringBeforeLast(".")
                val targetFile = targetDir / fileName
                val originalContent = sourceProvider.readShader(fileName) ?: continue
                val contentToWrite = originalContent
                val needsWrite = !fileSystem.exists(targetFile) ||
                    fileSystem.metadata(targetFile).size != contentToWrite.encodeToByteArray().size.toLong()
                if (needsWrite) {
                    fileSystem.write(targetFile) {
                        writeUtf8(contentToWrite)
                    }
                }
                shadersMap[key] = targetFile.toString().replace('\\', '/')
            }
        } catch (e: Exception) {
            co.touchlab.kermit.Logger
                .withTag("MpvShaderLibrary")
                .e(e) { "Failed extracting shaders" }
        }
    }

    public companion object {
        public val KNOWN_SHADERS: List<String> = listOf(
            "AMD_CAS.glsl",
            "Anamorphic_Edge_Stretch.glsl",
            "Ani4Kv2_ArtCNN_C4F16_i2_CMP.glsl",
            "Ani4Kv2_ArtCNN_C4F32_i2_CMP.glsl",
            "Anime4K_3DGraphics_AA_Upscale_x2_US.glsl",
            "Anime4K_3DGraphics_Upscale_x2_US.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Darken_Fast.glsl",
            "Anime4K_Darken_HQ.glsl",
            "Anime4K_Darken_VeryFast.glsl",
            "Anime4K_Deblur_DoG.glsl",
            "Anime4K_Deblur_Original.glsl",
            "Anime4K_Denoise_Bilateral_Mean.glsl",
            "Anime4K_Denoise_Bilateral_Median.glsl",
            "Anime4K_Denoise_Bilateral_Mode.glsl",
            "Anime4K_Restore_CNN_L.glsl",
            "Anime4K_Restore_CNN_M.glsl",
            "Anime4K_Restore_CNN_S.glsl",
            "Anime4K_Restore_CNN_Soft_L.glsl",
            "Anime4K_Restore_CNN_Soft_M.glsl",
            "Anime4K_Restore_CNN_Soft_S.glsl",
            "Anime4K_Restore_CNN_Soft_UL.glsl",
            "Anime4K_Restore_CNN_Soft_VL.glsl",
            "Anime4K_Restore_CNN_UL.glsl",
            "Anime4K_Restore_CNN_VL.glsl",
            "Anime4K_Restore_GAN_UL.glsl",
            "Anime4K_Restore_GAN_UUL.glsl",
            "Anime4K_Thin_Fast.glsl",
            "Anime4K_Thin_HQ.glsl",
            "Anime4K_Thin_VeryFast.glsl",
            "Anime4K_Upscale_CNN_x2_L.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
            "Anime4K_Upscale_CNN_x2_UL.glsl",
            "Anime4K_Upscale_CNN_x2_VL.glsl",
            "Anime4K_Upscale_Deblur_DoG_x2.glsl",
            "Anime4K_Upscale_Deblur_Original_x2.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_L.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_S.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_UL.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_VL.glsl",
            "Anime4K_Upscale_DoG_x2.glsl",
            "Anime4K_Upscale_DTD_x2.glsl",
            "Anime4K_Upscale_GAN_x2_M.glsl",
            "Anime4K_Upscale_GAN_x2_S.glsl",
            "Anime4K_Upscale_GAN_x3_L.glsl",
            "Anime4K_Upscale_GAN_x3_VL.glsl",
            "Anime4K_Upscale_GAN_x4_UL.glsl",
            "Anime4K_Upscale_GAN_x4_UUL.glsl",
            "Anime4K_Upscale_Original_x2.glsl",
            "KrigBilateral.glsl",
            "RAVU_Lite_r3.glsl",
        )

        public fun optimizeShaderContent(
            fileName: String,
            content: String,
        ): String = content
    }
}
