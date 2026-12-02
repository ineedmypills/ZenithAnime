package com.pilldev.zenith.data.model

public data class ResolvedMedia(
    val url: String,
    val qualities: Map<String, String> = emptyMap(),
    val headers: Map<String, String> = emptyMap(),
)
