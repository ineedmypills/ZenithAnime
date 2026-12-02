package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.ProviderId

public data class ProviderPackageArchive(
    val providerId: ProviderId,
    val sha256: String,
    val bytes: ByteArray,
    val modifiedAtMillis: Long,
)
