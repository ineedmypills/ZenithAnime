package com.pilldev.zenith.provider.model

import kotlinx.serialization.Serializable

@Serializable
public data class ProviderLocaleBundle(
    val name: String? = null,
    val description: String? = null,
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val highlights: List<String> = emptyList(),
    val strings: Map<String, String> = emptyMap(),
)
