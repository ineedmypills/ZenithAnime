package com.pilldev.zenith.data.loader

import com.pilldev.zenith.domain.model.ArtifactDescriptor
import com.pilldev.zenith.domain.model.ProviderCatalogEntry
import com.pilldev.zenith.domain.model.ProviderCatalogIndex
import com.pilldev.zenith.domain.model.ProviderPlatform
import com.pilldev.zenith.provider.model.PluginManifest
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.toByteString

public class RepoIndexGenerator(
    private val json: Json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    },
) {
    public fun generateEntry(
        manifest: PluginManifest,
        zpkFileName: String,
        zpkBytes: ByteArray,
        availablePlatforms: Set<ProviderPlatform>,
        baseUrl: String = "",
        iconUrl: String? = null,
    ): ProviderCatalogEntry {
        require(availablePlatforms.isNotEmpty()) { "A provider package must support at least one platform" }
        val cleanBaseUrl = baseUrl.trimEnd('/')
        val artifactUrl = if (cleanBaseUrl.isBlank()) zpkFileName else "$cleanBaseUrl/$zpkFileName"
        val sha256 = zpkBytes.toByteString().sha256().hex()
        val artifact = ArtifactDescriptor(
            url = artifactUrl,
            sha256 = sha256,
        )

        return ProviderCatalogEntry(
            id = manifest.id,
            name = manifest.name,
            version = manifest.version,
            capabilities = manifest.capabilities,
            entryClass = manifest.entryClass,
            androidArtifact = artifact.takeIf { ProviderPlatform.ANDROID in availablePlatforms },
            desktopArtifact = artifact.takeIf { ProviderPlatform.DESKTOP in availablePlatforms },
            icon = iconUrl ?: manifest.icon,
            homepage = manifest.homepage,
            description = manifest.description,
            pros = manifest.pros,
            cons = manifest.cons,
            highlights = manifest.highlights,
            badges = manifest.badges,
            contentTypes = manifest.contentTypes,
            targetLanguages = manifest.targetLanguages,
            isNsfw = manifest.isNsfw,
            i18n = manifest.i18n,
            localizedNames = manifest.localizedNames,
            localizedDescriptions = manifest.localizedDescriptions,
            author = manifest.author,
            supportedModes = manifest.supportedModes,
        )
    }

    public fun generateIndex(
        entries: List<ProviderCatalogEntry>,
        version: Int = 1,
    ): ProviderCatalogIndex =
        ProviderCatalogIndex(
            version = version,
            providers = entries,
        )

    public fun generateIndexJson(
        entries: List<ProviderCatalogEntry>,
        version: Int = 1,
    ): String {
        val index = generateIndex(entries, version)
        return json.encodeToString(ProviderCatalogIndex.serializer(), index)
    }
}
