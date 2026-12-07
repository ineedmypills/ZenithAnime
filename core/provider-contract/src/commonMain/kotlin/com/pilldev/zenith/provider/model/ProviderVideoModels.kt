package com.pilldev.zenith.provider.model

import kotlinx.serialization.Serializable

@Serializable
public enum class ProviderTranslationType {
    DUB,
    VO,
    SUB,
    ORIGINAL,
    UNKNOWN,
}

@Serializable
public data class StreamHeaderUpdateRule(
    val jsonPath: String,
    val headerName: String,
    val headerPrefix: String? = null,
)

@Serializable
public data class StreamSessionConfig(
    val wsUrl: String? = null,
    val wsHeaders: Map<String, String> = emptyMap(),
    val wsInitMessages: List<String> = emptyList(),
    val wsHeartbeatMs: Long? = null,
    val wsHeartbeatTemplate: String? = null,
    val wsHeaderUpdates: List<StreamHeaderUpdateRule> = emptyList(),
    val useLocalProxy: Boolean = false,
)

@Serializable
public data class ProviderMediaStream(
    val url: String,
    val quality: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val isHls: Boolean = false,
    val format: String? = null,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val subtitles: List<ProviderSubtitle> = emptyList(),
    val session: StreamSessionConfig? = null,
)

@Serializable
public data class ProviderEpisode(
    val number: Int = 0,
    val url: String = "",
    val quality: Map<String, String>? = null,
    val providerId: ProviderId? = null,
    val displayNumber: String? = null,
    val name: String? = null,
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val airDate: String? = null,
)

@Serializable
public data class ProviderVideoSource(
    val name: String = "",
    val translationName: String = "",
    val translationType: ProviderTranslationType = ProviderTranslationType.VO,
    val episodes: List<ProviderEpisode> = emptyList(),
    val qualities: Map<String, String>? = null,
)
