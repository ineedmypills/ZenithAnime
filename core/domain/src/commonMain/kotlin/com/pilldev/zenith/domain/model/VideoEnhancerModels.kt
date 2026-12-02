package com.pilldev.zenith.domain.model

public enum class EnhancerEngine(
    public val rawId: String,
) {
    OFF("off"),
    ANIME4K("Anime4K"),
    ART_CNN("ArtCNN"),
    GAN("GAN"),
    RAVU("RAVU"),
    CGI_3D("3D CGI"),
    AMD_CAS("CAS"),
    ;

    public companion object {
        public fun fromRawId(rawId: String): EnhancerEngine =
            when {
                rawId.equals("off", ignoreCase = true) -> OFF
                rawId.startsWith("ArtCNN") -> ART_CNN
                rawId.startsWith("GAN") -> GAN
                rawId == "RAVU" -> RAVU
                rawId == "3D CGI" -> CGI_3D
                rawId == "CAS" -> AMD_CAS
                else -> ANIME4K
            }
    }
}

public enum class Anime4kPreset(
    public val rawId: String
) {
    MODE_A("Чёткость"),
    MODE_B("Баланс"),
    MODE_C("Очистка"),
    MODE_A_A("Чёткость+"),
    MODE_B_B("Баланс+"),
    MODE_C_A("Восстановление");

    public companion object {
        public fun fromRawId(rawId: String): Anime4kPreset = entries.find { it.rawId == rawId } ?: MODE_A
    }
}

public enum class GpuProfile(
    public val rawId: String
) {
    LIGHT("Легко"),
    OPTIMAL("Оптимально"),
    HIGH("Высокое"),
    MAXIMUM("Максимум");

    public companion object {
        public fun fromRawId(rawId: String): GpuProfile = entries.find { it.rawId == rawId } ?: OPTIMAL
    }
}

public enum class ArtCnnModel(
    public val rawId: String
) {
    C4F16_FAST("C4F16 (Mobile Fast)"),
    C4F32_HQ("C4F32 (HQ Master)");

    public companion object {
        public fun fromRawId(rawId: String): ArtCnnModel = if (rawId.contains("C4F16")) C4F16_FAST else C4F32_HQ
    }
}

public enum class GanPreset(
    public val rawId: String
) {
    RESTORE_UL("GAN Restore (UL)"),
    RESTORE_UUL("GAN Restore (UUL)"),
    UPSCALE_X2("GAN Upscale x2"),
    UPSCALE_X3("GAN Upscale x3"),
    UPSCALE_X4("GAN Upscale x4");

    public companion object {
        public fun fromRawId(rawId: String): GanPreset = entries.find { rawId.startsWith(it.rawId) } ?: RESTORE_UL
    }
}
