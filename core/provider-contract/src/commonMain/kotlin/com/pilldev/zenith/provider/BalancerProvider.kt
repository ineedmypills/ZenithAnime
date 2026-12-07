package com.pilldev.zenith.provider

import com.pilldev.zenith.provider.model.BalancedTranslation
import com.pilldev.zenith.provider.model.ProviderResult

/**
 * Capability interface for balancer providers that normalize raw translation/voiceover names,
 * classify their type (Original / Subtitles / Voiceover / Dub), and supply studio logos.
 */
public interface BalancerProvider : ZenithProvider {
    public suspend fun resolveTranslations(
        rawNames: List<String>,
    ): ProviderResult<Map<String, BalancedTranslation>>
}
