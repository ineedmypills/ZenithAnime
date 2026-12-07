package com.pilldev.zenith.provider.model

import kotlinx.serialization.Serializable

public const val PACKAGE_FORMAT: String = "zpk"
public const val CURRENT_MODULE_API_VERSION: String = "1.0.0"

@Serializable
public data class PluginArtifactEntry(
    val jvm: String = "provider.jar",
    val android: String = "provider.dex",
    val js: String = "index.js",
)

@Serializable
public data class PluginManifest(
    val id: ProviderId,
    val name: String,
    val version: String,
    val sdkVersion: String = ProviderSdkInfo.VERSION,
    val packageFormat: String = PACKAGE_FORMAT,
    val moduleApiVersion: String = CURRENT_MODULE_API_VERSION,
    val entrypoint: String = "index.js",
    val description: String = "",
    val author: String? = null,
    val homepage: String? = null,
    val icon: String? = null,
    val capabilities: Set<ProviderCapability> = emptySet(),
    val hosts: List<String> = emptyList(),
    val entry: PluginArtifactEntry = PluginArtifactEntry(),
    val entryClass: String = "",
    val settings: String? = null,
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val highlights: List<String> = emptyList(),
    val badges: Set<ProviderBadge> = emptySet(),
    val contentTypes: Set<ContentType> = emptySet(),
    val targetLanguages: List<String> = emptyList(),
    val isNsfw: Boolean = false,
    val changelog: Map<String, String> = emptyMap(),
    val i18n: Map<String, ProviderLocaleBundle> = emptyMap(),
    val rateLimit: ProviderRateLimitSpec? = null,
    val settingsSchema: List<ProviderSettingSpec> = emptyList(),
    val mirrors: List<ProviderMirrorSpec> = emptyList(),
    val localizedNames: Map<String, String> = emptyMap(),
    val localizedDescriptions: Map<String, String> = emptyMap(),
    val supportedModes: List<String> = emptyList(),
)

public fun PluginManifest.localizedName(locale: String? = null): String {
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

public fun PluginManifest.localizedDescription(locale: String? = null): String {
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

public fun PluginManifest.localizedPros(locale: String? = null): List<String> {
    if (locale.isNullOrBlank()) return pros
    val exactBundle = i18n[locale]?.pros?.takeIf { it.isNotEmpty() }
    if (exactBundle != null) return exactBundle
    val lang = locale.substringBefore('-').substringBefore('_')
    val langBundle = i18n[lang]?.pros?.takeIf { it.isNotEmpty() }
    return langBundle ?: pros
}

public fun PluginManifest.localizedCons(locale: String? = null): List<String> {
    if (locale.isNullOrBlank()) return cons
    val exactBundle = i18n[locale]?.cons?.takeIf { it.isNotEmpty() }
    if (exactBundle != null) return exactBundle
    val lang = locale.substringBefore('-').substringBefore('_')
    val langBundle = i18n[lang]?.cons?.takeIf { it.isNotEmpty() }
    return langBundle ?: cons
}

public fun PluginManifest.localizedHighlights(locale: String? = null): List<String> {
    if (locale.isNullOrBlank()) return highlights
    val exactBundle = i18n[locale]?.highlights?.takeIf { it.isNotEmpty() }
    if (exactBundle != null) return exactBundle
    val lang = locale.substringBefore('-').substringBefore('_')
    val langBundle = i18n[lang]?.highlights?.takeIf { it.isNotEmpty() }
    return langBundle ?: highlights
}

public fun PluginManifest.localizedString(
    key: String,
    locale: String? = null,
    fallback: String? = null,
): String {
    if (locale.isNullOrBlank()) return fallback ?: key
    val exact = i18n[locale]?.strings?.get(key)
    if (exact != null) return exact
    val lang = locale.substringBefore('-').substringBefore('_')
    val langMatch = i18n[lang]?.strings?.get(key)
    return langMatch ?: fallback ?: key
}

public fun PluginManifest.toSettingsSchema(): SettingsSchema {
    val items = mutableListOf<SettingItemSpec>()
    val mirrorSetting = settingsSchema.firstOrNull { it.type == SettingType.MIRROR_LIST }
    if (mirrors.isNotEmpty() && mirrorSetting == null) {
        items.add(
            SettingItemSpec.MirrorList(
                key = "base_url",
                title = "Mirrors",
                description = "List of available working provider mirrors",
                defaultMirrors = mirrors.map { it.url },
                allowCustom = true,
            ),
        )
    }
    for (spec in settingsSchema) {
        when (spec.type) {
            SettingType.BOOLEAN -> {
                items.add(
                    SettingItemSpec.Toggle(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        defaultValue = spec.defaultValue?.toBooleanStrictOrNull() ?: false,
                    ),
                )
            }
            SettingType.PASSWORD -> {
                items.add(
                    SettingItemSpec.Text(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        defaultValue = spec.defaultValue.orEmpty(),
                        placeholder = spec.defaultValue.orEmpty(),
                        isSecret = true,
                        required = spec.required,
                    ),
                )
            }
            SettingType.SELECT -> {
                items.add(
                    SettingItemSpec.Choice(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        options = spec.options.map { ChoiceOption(value = it, label = it) },
                        defaultValue = spec.defaultValue.orEmpty(),
                    ),
                )
            }
            SettingType.MIRROR_LIST -> {
                items.add(
                    SettingItemSpec.MirrorList(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        defaultMirrors = spec.defaultMirrors.ifEmpty { mirrors.map { it.url } },
                        allowCustom = spec.allowCustom,
                    ),
                )
            }
            SettingType.ACTION -> {
                items.add(
                    SettingItemSpec.Action(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        buttonLabel = spec.buttonLabel ?: spec.label,
                        actionId = spec.actionId ?: spec.key,
                    ),
                )
            }
            SettingType.AUTH_FORM -> {
                items.add(
                    SettingItemSpec.AuthForm(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        authType = spec.authType,
                        loginUrl = spec.loginUrl,
                    ),
                )
            }
            SettingType.INFO -> {
                items.add(
                    SettingItemSpec.Info(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        steps = spec.steps,
                        url = spec.url,
                        buttonLabel = spec.buttonLabel,
                    ),
                )
            }
            SettingType.STRING, SettingType.URL -> {
                items.add(
                    SettingItemSpec.Text(
                        key = spec.key,
                        title = spec.label,
                        description = spec.description,
                        defaultValue = spec.defaultValue.orEmpty(),
                        placeholder = spec.defaultValue.orEmpty(),
                        isSecret = false,
                        required = spec.required,
                    ),
                )
            }
        }
    }
    return SettingsSchema(items = items)
}
