package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

@Serializable
public data class DubbingStudio(
    val id: String,
    val name: String,
    val shortName: String,
    val logoFilePath: String? = null,
)
