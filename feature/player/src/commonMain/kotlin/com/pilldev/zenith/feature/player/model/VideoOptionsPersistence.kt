package com.pilldev.zenith.feature.player.model

import com.pilldev.zenith.domain.repository.PlayerSettingsRepository

internal object VideoOptionsPersistence {
    private const val DEBAND_PRESET_PREFIX = "zenith:deband_preset:"
    private const val TONE_MAPPING_PREFIX = "zenith:tone_mapping:"

    private val validDebandPresets = setOf("light", "medium", "strong")
    private val validToneMappingAlgorithms = setOf("auto", "spline", "bt.2446a", "mobius", "reinhard")

    fun readDebandPreset(defaultShaders: Set<String>): String =
        defaultShaders
            .firstOrNull { it.startsWith(DEBAND_PRESET_PREFIX) }
            ?.removePrefix(DEBAND_PRESET_PREFIX)
            ?.takeIf { it in validDebandPresets }
            ?: "medium"

    fun writeDebandPreset(
        defaultShaders: Set<String>,
        preset: String,
    ): Set<String> {
        val normalized = preset.takeIf { it in validDebandPresets } ?: "medium"
        return defaultShaders.filterNot { it.startsWith(DEBAND_PRESET_PREFIX) }.toSet() +
            "$DEBAND_PRESET_PREFIX$normalized"
    }

    fun readToneMappingAlgorithm(defaultShaders: Set<String>): String =
        defaultShaders
            .firstOrNull { it.startsWith(TONE_MAPPING_PREFIX) }
            ?.removePrefix(TONE_MAPPING_PREFIX)
            ?.takeIf { it in validToneMappingAlgorithms }
            ?: "auto"

    fun writeToneMappingAlgorithm(
        defaultShaders: Set<String>,
        algorithm: String,
    ): Set<String> {
        val normalized = algorithm.takeIf { it in validToneMappingAlgorithms } ?: "auto"
        return defaultShaders.filterNot { it.startsWith(TONE_MAPPING_PREFIX) }.toSet() +
            "$TONE_MAPPING_PREFIX$normalized"
    }
}

internal fun PlayerSettingsRepository.setDebandPreset(preset: String) {
    updateVideoQuality { prefs ->
        prefs.copy(defaultShaders = VideoOptionsPersistence.writeDebandPreset(prefs.defaultShaders, preset))
    }
}

internal fun PlayerSettingsRepository.setToneMappingAlgorithm(algorithm: String) {
    updateVideoQuality { prefs ->
        prefs.copy(defaultShaders = VideoOptionsPersistence.writeToneMappingAlgorithm(prefs.defaultShaders, algorithm))
    }
}
