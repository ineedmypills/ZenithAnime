package com.pilldev.zenith.provider.model

import kotlinx.serialization.Serializable

@Serializable
public data class ProviderRateLimitSpec(
    val maxRequests: Int = 10,
    val windowMs: Long = 1000L,
)
