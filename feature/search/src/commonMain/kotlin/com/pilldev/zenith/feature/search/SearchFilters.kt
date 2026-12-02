package com.pilldev.zenith.feature.search

import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf

public data class SearchFilters(
    val selectedGenres: ImmutableSet<Int> = persistentSetOf(),
    val rating: String? = null,
    val kind: String? = null,
    val status: String? = null,
    val order: String = "popularity",
) {
    public fun isEmpty(): Boolean = selectedGenres.isEmpty() && rating == null && kind == null && status == null && order == "popularity"
}
