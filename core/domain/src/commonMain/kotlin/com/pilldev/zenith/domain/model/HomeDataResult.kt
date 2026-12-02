package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class HomeDataResult(
    val trending: List<Anime>,
    val seasonal: List<Anime>,
)
