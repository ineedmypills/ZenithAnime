package com.pilldev.zenith.provider.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public sealed interface CatalogFilter {
    val id: String
    val name: String
    val isAvailable: Boolean
    val unavailableReason: String?

    @Serializable
    @SerialName("select")
    public data class Select(
        override val id: String,
        override val name: String,
        val options: List<String>,
        val optionLabels: Map<String, String> = emptyMap(),
        val defaultIndex: Int = 0,
        override val isAvailable: Boolean = true,
        override val unavailableReason: String? = null,
    ) : CatalogFilter

    @Serializable
    @SerialName("multi_select")
    public data class MultiSelect(
        override val id: String,
        override val name: String,
        val options: List<String>,
        val optionLabels: Map<String, String> = emptyMap(),
        val defaultSelected: List<String> = emptyList(),
        override val isAvailable: Boolean = true,
        override val unavailableReason: String? = null,
    ) : CatalogFilter

    @Serializable
    @SerialName("text")
    public data class Text(
        override val id: String,
        override val name: String,
        val defaultValue: String = "",
        override val isAvailable: Boolean = true,
        override val unavailableReason: String? = null,
    ) : CatalogFilter

    @Serializable
    @SerialName("tri_state")
    public data class TriState(
        override val id: String,
        override val name: String,
        val defaultValue: Int = 0, // 0 = ignored, 1 = included, 2 = excluded
        override val isAvailable: Boolean = true,
        override val unavailableReason: String? = null,
    ) : CatalogFilter

    @Serializable
    @SerialName("sort")
    public data class Sort(
        override val id: String,
        override val name: String,
        val options: List<String>,
        val optionLabels: Map<String, String> = emptyMap(),
        val defaultIndex: Int = 0,
        val defaultAscending: Boolean = false,
        override val isAvailable: Boolean = true,
        override val unavailableReason: String? = null,
    ) : CatalogFilter
}

@Serializable
public data class FilterGroup(
    val name: String,
    val filters: List<CatalogFilter> = emptyList(),
    val isAvailable: Boolean = true,
    val unavailableReason: String? = null,
)

@Serializable
public data class CatalogRatingTier(
    val id: String,
    val label: String,
    val allowsAdultToggle: Boolean = false,
)

@Serializable
public data class CatalogContentPolicy(
    val supportsAgeRating: Boolean = false,
    val ratingTiers: List<CatalogRatingTier> = emptyList(),
    val supportsAdultToggle: Boolean = false,
    val unsupportedReason: String? = null,
)
