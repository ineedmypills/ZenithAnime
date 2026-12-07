package com.pilldev.zenith.domain.model

public enum class EnhancerEngine(
    public val rawId: String,
) {
    OFF("off"),
    ANIME4K("Anime4K"),
    ANIME4K_ULTRA("Anime4K-Ultra"),
    ART_CNN("ArtCNN"),
    RAVU("RAVU"),
    ;

    public companion object {
        public fun fromRawId(rawId: String): EnhancerEngine =
            when {
                rawId.equals("off", ignoreCase = true) ||
                    rawId.equals("Выкл", ignoreCase = true) ||
                    rawId.equals("CAS", ignoreCase = true) -> OFF
                rawId.startsWith("Anime4K-Ultra", ignoreCase = true) -> ANIME4K_ULTRA
                rawId.startsWith("ArtCNN", ignoreCase = true) -> ART_CNN
                rawId.equals("RAVU", ignoreCase = true) -> RAVU
                else -> ANIME4K
            }
    }
}

public enum class Anime4kUltraMode {
    BASE,
    DEBLUR,
    SHARP,
}

public enum class Anime4kUltraPreset(
    public val rawId: String,
    public val shaderKey: String,
    public val mode: Anime4kUltraMode,
) {
    BASE("Anime4K-Ultra Base", "Anime4K-Ultra", Anime4kUltraMode.BASE),
    DBL("Anime4K-Ultra DbL", "Anime4K-Ultra_DbL", Anime4kUltraMode.DEBLUR),
    DBM("Anime4K-Ultra DbM", "Anime4K-Ultra_DbM", Anime4kUltraMode.DEBLUR),
    DBH("Anime4K-Ultra DbH", "Anime4K-Ultra_DbH", Anime4kUltraMode.DEBLUR),
    DBH_SHARP("Anime4K-Ultra DbH Sharp", "Anime4K-Ultra_DbH_Sharp", Anime4kUltraMode.DEBLUR),
    SH("Anime4K-Ultra Sh", "Anime4K-Ultra_Sh", Anime4kUltraMode.SHARP),
    SSH("Anime4K-Ultra SSh", "Anime4K-Ultra_SSh", Anime4kUltraMode.SHARP),
    ;

    public companion object {
        public fun defaultFor(mode: Anime4kUltraMode): Anime4kUltraPreset =
            when (mode) {
                Anime4kUltraMode.BASE -> BASE
                Anime4kUltraMode.DEBLUR -> DBM
                Anime4kUltraMode.SHARP -> SH
            }

        public fun presetsFor(mode: Anime4kUltraMode): List<Anime4kUltraPreset> =
            entries.filter { it.mode == mode }

        public fun fromRawId(rawId: String): Anime4kUltraPreset =
            entries.find {
                it.rawId.equals(rawId, ignoreCase = true) ||
                    it.shaderKey.equals(rawId, ignoreCase = true)
            } ?: DBM
    }
}

public enum class Anime4kPreset(
    public val rawId: String,
) {
    MODE_A("Чёткость"),
    MODE_B("Баланс"),
    MODE_C("Очистка"),
    MODE_A_A("Чёткость+"),
    MODE_B_B("Баланс+"),
    MODE_C_A("Восстановление"),
    ;

    public companion object {
        public fun fromRawId(rawId: String): Anime4kPreset = entries.find { it.rawId == rawId } ?: MODE_A
    }
}

public enum class GpuProfile(
    public val rawId: String,
) {
    LIGHT("Легко"),
    OPTIMAL("Оптимально"),
    HIGH("Высокое"),
    MAXIMUM("Максимум"),
    ;

    public companion object {
        public fun fromRawId(rawId: String): GpuProfile = entries.find { it.rawId == rawId } ?: OPTIMAL
    }
}

public enum class ArtCnnModel(
    public val rawId: String,
) {
    C4F16_FAST("C4F16 (Mobile Fast)"),
    C4F32_HQ("C4F32 (HQ Master)"),
    ;

    public companion object {
        public fun fromRawId(rawId: String): ArtCnnModel = if (rawId.contains("C4F16")) C4F16_FAST else C4F32_HQ
    }
}
