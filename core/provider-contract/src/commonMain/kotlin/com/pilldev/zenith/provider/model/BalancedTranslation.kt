package com.pilldev.zenith.provider.model

import kotlinx.serialization.Serializable

/**
 * Normalized studio or localization entry returned by a [com.pilldev.zenith.provider.BalancerProvider].
 *
 * @property id Stable identifier for the studio or localization group (e.g. `"anilibria"`).
 * @property displayName Human-readable canonical studio name.
 * @property shortName Optional 1-3 character monogram fallback when no logo asset is provided.
 * @property type Normalized translation category ([ProviderTranslationType.VO], [ProviderTranslationType.DUB],
 *   [ProviderTranslationType.SUB], or [ProviderTranslationType.ORIGINAL]).
 * @property logoPath Optional relative path to a `.svg` or `.png` asset inside the `.zpk` package (e.g. `"assets/studio.svg"`).
 */
@Serializable
public data class BalancedTranslationItem(
    val id: String,
    val displayName: String,
    val shortName: String? = null,
    val type: ProviderTranslationType = ProviderTranslationType.VO,
    val logoPath: String? = null,
)

/**
 * Balanced result for a single raw translation/voiceover name.
 *
 * Supports both single-studio translations and multi-studio collaborations.
 */
@Serializable
public data class BalancedTranslation(
    val studios: List<BalancedTranslationItem> = emptyList(),
)
