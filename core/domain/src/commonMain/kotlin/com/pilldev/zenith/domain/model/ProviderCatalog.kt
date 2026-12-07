package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.ContentType
import com.pilldev.zenith.provider.model.ProviderBadge
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderLocaleBundle
import kotlinx.serialization.Serializable

@Serializable
public data class ArtifactDescriptor(
    val url: String,
    val sha256: String,
)

public enum class ProviderPlatform {
    ANDROID,
    DESKTOP,
}

@Serializable
public data class ProviderCatalogEntry(
    val id: ProviderId,
    val name: String,
    val version: String,
    val capabilities: Set<ProviderCapability>,
    val entryClass: String = "",
    val artifact: ArtifactDescriptor? = null,
    val androidArtifact: ArtifactDescriptor? = null,
    val desktopArtifact: ArtifactDescriptor? = null,
    val icon: String? = null,
    val homepage: String? = null,
    val description: String? = null,
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val highlights: List<String> = emptyList(),
    val badges: Set<ProviderBadge> = emptySet(),
    val contentTypes: Set<ContentType> = emptySet(),
    val targetLanguages: List<String> = emptyList(),
    val isNsfw: Boolean = false,
    val i18n: Map<String, ProviderLocaleBundle> = emptyMap(),
    val localizedNames: Map<String, String> = emptyMap(),
    val localizedDescriptions: Map<String, String> = emptyMap(),
    val author: String? = null,
    val supportedModes: List<String> = emptyList(),
) {
    public fun artifactFor(platform: ProviderPlatform): ArtifactDescriptor? =
        artifact ?: when (platform) {
            ProviderPlatform.ANDROID -> androidArtifact
            ProviderPlatform.DESKTOP -> desktopArtifact
        }

    public fun localizedName(locale: String? = null): String {
        if (locale.isNullOrBlank()) return name
        val exactBundle = i18n[locale]?.name
        if (!exactBundle.isNullOrBlank()) return exactBundle
        val lang = locale.substringBefore('-').substringBefore('_')
        val langBundle = i18n[lang]?.name
        if (!langBundle.isNullOrBlank()) return langBundle
        val exact = localizedNames[locale]
        if (!exact.isNullOrBlank()) return exact
        val langName = localizedNames[lang]
        if (!langName.isNullOrBlank()) return langName
        return name
    }

    public fun localizedDescription(locale: String? = null): String? {
        if (locale.isNullOrBlank()) return description
        val exactBundle = i18n[locale]?.description
        if (!exactBundle.isNullOrBlank()) return exactBundle
        val lang = locale.substringBefore('-').substringBefore('_')
        val langBundle = i18n[lang]?.description
        if (!langBundle.isNullOrBlank()) return langBundle
        val exact = localizedDescriptions[locale]
        if (!exact.isNullOrBlank()) return exact
        val langDesc = localizedDescriptions[lang]
        if (!langDesc.isNullOrBlank()) return langDesc
        return description
    }

    public fun localizedPros(locale: String? = null): List<String> {
        if (locale.isNullOrBlank()) return pros
        val exactBundle = i18n[locale]?.pros?.takeIf { it.isNotEmpty() }
        if (exactBundle != null) return exactBundle
        val lang = locale.substringBefore('-').substringBefore('_')
        val langBundle = i18n[lang]?.pros?.takeIf { it.isNotEmpty() }
        return langBundle ?: pros
    }

    public fun localizedCons(locale: String? = null): List<String> {
        if (locale.isNullOrBlank()) return cons
        val exactBundle = i18n[locale]?.cons?.takeIf { it.isNotEmpty() }
        if (exactBundle != null) return exactBundle
        val lang = locale.substringBefore('-').substringBefore('_')
        val langBundle = i18n[lang]?.cons?.takeIf { it.isNotEmpty() }
        return langBundle ?: cons
    }

    public fun localizedHighlights(locale: String? = null): List<String> {
        if (locale.isNullOrBlank()) return highlights
        val exactBundle = i18n[locale]?.highlights?.takeIf { it.isNotEmpty() }
        if (exactBundle != null) return exactBundle
        val lang = locale.substringBefore('-').substringBefore('_')
        val langBundle = i18n[lang]?.highlights?.takeIf { it.isNotEmpty() }
        return langBundle ?: highlights
    }
}

@Serializable
public data class ProviderCatalogIndex(
    val version: Int = 1,
    val name: String? = null,
    val description: String? = null,
    val icon: String? = null,
    val providers: List<ProviderCatalogEntry> = emptyList(),
)
