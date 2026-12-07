package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.ProviderId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProviderCatalogEntryTest {
    private val androidArtifact = ArtifactDescriptor("https://example.org/provider-android.zpk", "android-hash")
    private val desktopArtifact = ArtifactDescriptor("https://example.org/provider-desktop.zpk", "desktop-hash")

    @Test
    fun artifactFor_selectsDesktopArtifactWithoutAndroidFallback() {
        val entry = entry(desktopArtifact = desktopArtifact)

        assertEquals(desktopArtifact, entry.artifactFor(ProviderPlatform.DESKTOP))
        assertNull(entry.artifactFor(ProviderPlatform.ANDROID))
    }

    @Test
    fun artifactFor_selectsAndroidArtifactWithoutDesktopFallback() {
        val entry = entry(androidArtifact = androidArtifact)

        assertEquals(androidArtifact, entry.artifactFor(ProviderPlatform.ANDROID))
        assertNull(entry.artifactFor(ProviderPlatform.DESKTOP))
    }

    @Test
    fun artifactFor_selectsMatchingArtifactWhenBothAreAvailable() {
        val entry = entry(androidArtifact, desktopArtifact)

        assertEquals(androidArtifact, entry.artifactFor(ProviderPlatform.ANDROID))
        assertEquals(desktopArtifact, entry.artifactFor(ProviderPlatform.DESKTOP))
    }

    @Test
    fun artifactFor_returnsNullWhenPlatformIsUnsupported() {
        val entry = entry()

        assertNull(entry.artifactFor(ProviderPlatform.ANDROID))
        assertNull(entry.artifactFor(ProviderPlatform.DESKTOP))
    }

    @Test
    fun artifactFor_usesUnifiedArtifactForAllPlatforms() {
        val unified = ArtifactDescriptor("https://github.com/org/repo/releases/download/v1.1.0/anilibria.zpk", "sha256-hash")
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val rawJson =
            """
            {
                "id": "anilibria",
                "name": "AniLibria",
                "version": "1.1.0",
                "capabilities": ["CATALOG"],
                "artifact": {"url": "${unified.url}", "sha256": "${unified.sha256}"}
            }
            """.trimIndent()
        val entry = json.decodeFromString(ProviderCatalogEntry.serializer(), rawJson)

        assertEquals(unified, entry.artifactFor(ProviderPlatform.ANDROID))
        assertEquals(unified, entry.artifactFor(ProviderPlatform.DESKTOP))
    }

    @Test
    fun deserialization_succeedsWithoutEntryClassForPortableProvider() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val rawJson =
            """
            {
                "id": "portable.provider",
                "name": "Portable Provider",
                "version": "1.0.0",
                "capabilities": ["CATALOG"],
                "desktopArtifact": {"url": "https://example.org/p.zpk", "sha256": "abc"}
            }
            """.trimIndent()
        val entry = json.decodeFromString(ProviderCatalogEntry.serializer(), rawJson)
        assertEquals("", entry.entryClass)
        assertEquals(ProviderId("portable.provider"), entry.id)
        assertEquals("https://example.org/p.zpk", entry.desktopArtifact?.url)
    }

    @Test
    fun deserialization_includesAuthorAndSupportedModes() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val rawJson =
            """
            {
                "id": "dual.provider",
                "name": "Dual Provider",
                "version": "1.0.0",
                "capabilities": ["CATALOG"],
                "author": "Zenith Team",
                "supportedModes": ["API", "SCRAPING"]
            }
            """.trimIndent()
        val entry = json.decodeFromString(ProviderCatalogEntry.serializer(), rawJson)
        assertEquals("Zenith Team", entry.author)
        assertEquals(listOf("API", "SCRAPING"), entry.supportedModes)
    }

    @Test
    fun localizedName_resolvesExactLocaleAndFallback() {
        val entry = entry().copy(
            name = "Default Name",
            i18n = mapOf(
                "ru" to com.pilldev.zenith.provider.model
                    .ProviderLocaleBundle(name = "Русское Имя"),
                "en" to com.pilldev.zenith.provider.model
                    .ProviderLocaleBundle(name = "English Name"),
            ),
            localizedNames = mapOf("es" to "Nombre Español", "de" to ""),
        )

        assertEquals("Русское Имя", entry.localizedName("ru"))
        assertEquals("English Name", entry.localizedName("en"))
        assertEquals("English Name", entry.localizedName("en-US"))
        assertEquals("Русское Имя", entry.localizedName("ru-RU"))
        assertEquals("Nombre Español", entry.localizedName("es"))
        assertEquals("Default Name", entry.localizedName("de")) // blank in map falls back to default
        assertEquals("Default Name", entry.localizedName("fr")) // absent falls back to default
        assertEquals("Default Name", entry.localizedName(null))
        assertEquals("Default Name", entry.localizedName(""))
    }

    @Test
    fun localizedDescription_resolvesExactLocaleAndFallback() {
        val entry = entry().copy(
            description = "Default Description",
            i18n = mapOf(
                "ru" to com.pilldev.zenith.provider.model
                    .ProviderLocaleBundle(description = "Русское Описание"),
                "en" to com.pilldev.zenith.provider.model
                    .ProviderLocaleBundle(description = "English Description"),
            ),
            localizedDescriptions = mapOf("ja" to "説明", "it" to ""),
        )

        assertEquals("Русское Описание", entry.localizedDescription("ru"))
        assertEquals("English Description", entry.localizedDescription("en"))
        assertEquals("English Description", entry.localizedDescription("en-GB"))
        assertEquals("説明", entry.localizedDescription("ja"))
        assertEquals("Default Description", entry.localizedDescription("it"))
        assertEquals("Default Description", entry.localizedDescription("unknown"))
        assertEquals("Default Description", entry.localizedDescription(null))
    }

    @Test
    fun localizedHighlights_resolvesLocaleAndFallbacks() {
        val entry = entry().copy(
            highlights = listOf("Highlight Base"),
            i18n = mapOf(
                "ru" to com.pilldev.zenith.provider.model
                    .ProviderLocaleBundle(highlights = listOf("Фишка RU")),
                "en" to com.pilldev.zenith.provider.model
                    .ProviderLocaleBundle(highlights = listOf("Feature EN")),
            ),
        )

        assertEquals(listOf("Фишка RU"), entry.localizedHighlights("ru"))
        assertEquals(listOf("Feature EN"), entry.localizedHighlights("en"))
        assertEquals(listOf("Feature EN"), entry.localizedHighlights("en-CA"))
        assertEquals(listOf("Highlight Base"), entry.localizedHighlights("fr"))
        assertEquals(listOf("Highlight Base"), entry.localizedHighlights(null))
    }

    @Test
    fun localizedProsAndCons_resolvesLocaleAndFallbacks() {
        val entry = entry().copy(
            pros = listOf("Pro Base"),
            cons = listOf("Con Base"),
            i18n = mapOf(
                "ru" to com.pilldev.zenith.provider.model.ProviderLocaleBundle(
                    pros = listOf("Плюс RU"),
                    cons = listOf("Минус RU"),
                ),
            ),
        )

        assertEquals(listOf("Плюс RU"), entry.localizedPros("ru"))
        assertEquals(listOf("Минус RU"), entry.localizedCons("ru"))
        assertEquals(listOf("Плюс RU"), entry.localizedPros("ru-KZ"))
        assertEquals(listOf("Pro Base"), entry.localizedPros("en"))
        assertEquals(listOf("Con Base"), entry.localizedCons("en"))
    }

    private fun entry(
        androidArtifact: ArtifactDescriptor? = null,
        desktopArtifact: ArtifactDescriptor? = null,
    ) = ProviderCatalogEntry(
        id = ProviderId("org.example.provider"),
        name = "Provider",
        version = "1.0.0",
        capabilities = emptySet(),
        entryClass = "org.example.Provider",
        androidArtifact = androidArtifact,
        desktopArtifact = desktopArtifact,
    )
}
