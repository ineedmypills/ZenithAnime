package com.pilldev.zenith.data.loader

import com.pilldev.zenith.provider.model.AuthType
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderMirrorSpec
import com.pilldev.zenith.provider.model.ProviderSettingSpec
import com.pilldev.zenith.provider.model.SettingType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

internal object ProviderPackageSettingsSchema {
    private val json = Json { ignoreUnknownKeys = true }

    fun apply(
        manifest: PluginManifest,
        rawSettingsJson: String?,
    ): PluginManifest {
        if (rawSettingsJson == null) return manifest
        val parsed = parse(rawSettingsJson)
        if (parsed.specs.isEmpty() && parsed.mirrors.isEmpty()) return manifest

        val explicit = manifest.settingsSchema.associateBy { it.key }
        require(explicit.size == manifest.settingsSchema.size) { "Provider manifest contains duplicate setting keys" }
        val mergedSpecs = (manifest.settingsSchema + parsed.specs).distinctBy { it.key }
        val mirrors = if (manifest.mirrors.isNotEmpty()) manifest.mirrors else parsed.mirrors
        return manifest.copy(settingsSchema = mergedSpecs, mirrors = mirrors)
    }

    private fun parse(source: String): ParsedSchema {
        val root = json.parseToJsonElement(source)
        val items = when (root) {
            is JsonArray -> root
            is JsonObject -> root["items"]?.jsonArray ?: return ParsedSchema()
            else -> return ParsedSchema()
        }
        require(items.size <= MAX_SETTING_ITEMS) { "Provider settings schema has too many items" }

        val specs = mutableListOf<ProviderSettingSpec>()
        val mirrors = mutableListOf<ProviderMirrorSpec>()
        val seenKeys = mutableSetOf<String>()
        val seenActionIds = mutableSetOf<String>()
        items.forEach { item ->
            val setting = item.jsonObject
            val type = setting.requiredString("type").uppercase()
            val id = setting.string("key") ?: setting.string("id")
            val rawMirrors = setting.stringList("mirrors", "defaultMirrors")
            val key = id ?: if (type == "ACTION") setting.string("actionId") else null
            require(key != null && key.matches(SETTING_KEY_PATTERN)) {
                "Provider setting has an invalid or missing key"
            }
            if (type == "ACTION") {
                val actionId = setting.string("actionId") ?: key
                require(actionId.matches(SETTING_KEY_PATTERN)) { "Provider action ID is invalid" }
                require(seenActionIds.add(actionId)) { "Provider settings schema contains duplicate action IDs" }
            } else {
                require(seenKeys.add(key)) { "Provider settings schema contains duplicate keys" }
            }
            val resolvedKey = key
            val label = setting.string("label") ?: setting.string("title") ?: resolvedKey
            require(label.length <= MAX_LABEL_LENGTH) { "Provider setting label exceeds the size limit" }
            val description = setting.string("description")?.also {
                require(it.length <= MAX_DESCRIPTION_LENGTH) { "Provider setting description exceeds the size limit" }
            }
            val defaultValue = setting.value("defaultValue") ?: setting.value("default")
            require(defaultValue == null || defaultValue.length <= MAX_DEFAULT_VALUE_LENGTH) {
                "Provider setting default exceeds the size limit"
            }
            val required = setting.boolean("required") ?: false

            val spec = when (type) {
                "STRING", "TEXT" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = if (setting.boolean("isSecret") == true) SettingType.PASSWORD else SettingType.STRING,
                        required = required,
                        defaultValue = defaultValue,
                        description = description,
                    )
                "PASSWORD" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.PASSWORD,
                        required = required,
                        defaultValue = defaultValue,
                        description = description,
                    )
                "URL" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.URL,
                        required = required,
                        defaultValue = defaultValue,
                        description = description,
                    )
                "BOOLEAN", "TOGGLE" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.BOOLEAN,
                        required = required,
                        defaultValue = defaultValue,
                        description = description,
                    )
                "SELECT", "CHOICE" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.SELECT,
                        required = required,
                        defaultValue = defaultValue,
                        description = description,
                        options = setting.stringList("options"),
                    )
                "MIRRORLIST", "MIRROR_LIST" -> {
                    rawMirrors.forEach { url ->
                        mirrors.add(
                            ProviderMirrorSpec(
                                url = url,
                                displayName = url,
                            ),
                        )
                    }
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.MIRROR_LIST,
                        required = required,
                        defaultValue = defaultValue,
                        description = description,
                        defaultMirrors = rawMirrors,
                        allowCustom = setting.boolean("allowCustom") ?: true,
                    )
                }
                "ACTION" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.ACTION,
                        description = description,
                        buttonLabel = setting.string("buttonLabel")?.also {
                            require(it.length <= MAX_LABEL_LENGTH) { "Provider action label exceeds the size limit" }
                        } ?: label,
                        actionId = setting.string("actionId") ?: resolvedKey,
                    )
                "AUTHFORM", "AUTH_FORM" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.AUTH_FORM,
                        required = required,
                        description = description,
                        authType = setting.string("authType")?.let { AuthType.valueOf(it.uppercase()) }
                            ?: AuthType.LOGIN_PASSWORD,
                        loginUrl = setting.string("loginUrl"),
                    )
                "INFO", "NOTE", "COMMENT" ->
                    ProviderSettingSpec(
                        key = resolvedKey,
                        label = label,
                        type = SettingType.INFO,
                        description = description,
                        steps = setting.stringList("steps"),
                        url = (setting.string("url") ?: setting.string("actionUrl"))?.also { url ->
                            require(url.startsWith("https://") || url.startsWith("http://")) {
                                "Provider info URL must use http or https"
                            }
                        },
                        buttonLabel = setting.string("buttonLabel")?.also {
                            require(it.length <= MAX_LABEL_LENGTH) { "Provider info button label exceeds the size limit" }
                        },
                    )
                else -> throw IllegalArgumentException("Unsupported provider setting type: $type")
            }
            specs.add(spec)
        }
        require(mirrors.size <= MAX_MIRRORS) { "Provider settings schema has too many mirrors" }
        require(mirrors.map { it.url }.toSet().size == mirrors.size) { "Provider settings schema contains duplicate mirrors" }
        return ParsedSchema(specs, mirrors)
    }

    private fun JsonObject.requiredString(key: String): String = string(key)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("Provider setting is missing $key")

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.boolean(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject.value(key: String): String? {
        val element = this[key] ?: return null
        if (element == JsonNull) return null
        return (element as? JsonPrimitive)?.contentOrNull
            ?: throw IllegalArgumentException("Provider setting $key must be a scalar value")
    }

    private fun JsonObject.stringList(vararg keys: String): List<String> {
        val value = keys.firstNotNullOfOrNull { this[it] } ?: return emptyList()
        val values = value.jsonArray.map { element ->
            (element as? JsonPrimitive)?.contentOrNull
                ?: (element as? JsonObject)?.get("value")?.let { (it as? JsonPrimitive)?.contentOrNull }
                ?: (element as? JsonObject)?.get("label")?.let { (it as? JsonPrimitive)?.contentOrNull }
                ?: throw IllegalArgumentException("Provider setting options must be strings")
        }
        require(values.size <= MAX_OPTIONS) { "Provider setting has too many options" }
        require(values.all { it.length <= MAX_OPTION_LENGTH }) { "Provider setting option exceeds the size limit" }
        return values
    }

    private data class ParsedSchema(
        val specs: List<ProviderSettingSpec> = emptyList(),
        val mirrors: List<ProviderMirrorSpec> = emptyList(),
    )

    private const val MAX_SETTING_ITEMS = 64
    private const val MAX_MIRRORS = 64
    private const val MAX_OPTIONS = 64
    private const val MAX_LABEL_LENGTH = 256
    private const val MAX_DESCRIPTION_LENGTH = 2_048
    private const val MAX_DEFAULT_VALUE_LENGTH = 4_096
    private const val MAX_OPTION_LENGTH = 4_096
    private val SETTING_KEY_PATTERN = Regex("[A-Za-z0-9._-]{1,128}")
}
