package com.pilldev.zenith.data.loader

import com.pilldev.zenith.domain.model.ProviderCatalogIndex
import com.pilldev.zenith.domain.model.ProviderPlatform
import com.pilldev.zenith.provider.model.PluginArtifactEntry
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.toByteString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import kotlin.test.assertFailsWith

class RepoIndexGeneratorTest {
    private val generator = RepoIndexGenerator()
    private val json = Json { ignoreUnknownKeys = true }

    private val sampleManifest = PluginManifest(
        id = ProviderId("org.example.community"),
        name = "Community Scraper",
        version = "2.1.0",
        capabilities = setOf(ProviderCapability.MEDIA_SOURCE, ProviderCapability.SUBTITLES),
        entry = PluginArtifactEntry(jvm = "provider.jar", android = "provider.dex"),
        entryClass = "org.example.CommunityScraper",
        homepage = "https://example.org",
        description = "A community scraper plugin",
        icon = "icon.png",
    )

    @Test
    fun generateEntry_calculatesCorrectSha256AndArtifactUrls() {
        val zpkBytes = "dummy binary bytes for catalog test".encodeToByteArray()
        val expectedSha256 = zpkBytes.toByteString().sha256().hex()

        val entry = generator.generateEntry(
            manifest = sampleManifest,
            zpkFileName = "community-v2.1.0.zpk",
            zpkBytes = zpkBytes,
            availablePlatforms = setOf(ProviderPlatform.ANDROID, ProviderPlatform.DESKTOP),
            baseUrl = "https://repo.example.org/plugins/",
            iconUrl = "https://repo.example.org/icons/community.png",
        )

        assertEquals("org.example.community", entry.id.value)
        assertEquals("Community Scraper", entry.name)
        assertEquals("2.1.0", entry.version)
        assertEquals("https://repo.example.org/plugins/community-v2.1.0.zpk", entry.androidArtifact?.url)
        assertEquals(expectedSha256, entry.androidArtifact?.sha256)
        assertEquals("https://repo.example.org/plugins/community-v2.1.0.zpk", entry.desktopArtifact?.url)
        assertEquals(expectedSha256, entry.desktopArtifact?.sha256)
        assertEquals("https://repo.example.org/icons/community.png", entry.icon)
    }

    @Test
    fun generateEntry_withEmptyBaseUrl_usesFileNameDirectly() {
        val zpkBytes = byteArrayOf(1, 2, 3, 4)
        val entry = generator.generateEntry(
            manifest = sampleManifest,
            zpkFileName = "pkg.zpk",
            zpkBytes = zpkBytes,
            availablePlatforms = setOf(ProviderPlatform.ANDROID, ProviderPlatform.DESKTOP),
            baseUrl = "",
        )

        assertEquals("pkg.zpk", entry.androidArtifact?.url)
        assertEquals("pkg.zpk", entry.desktopArtifact?.url)
        assertEquals("icon.png", entry.icon)
    }

    @Test
    fun generateIndexJson_producesValidCatalogJson() {
        val zpkBytes = "binary".encodeToByteArray()
        val entry = generator.generateEntry(
            manifest = sampleManifest,
            zpkFileName = "plugin.zpk",
            zpkBytes = zpkBytes,
            availablePlatforms = setOf(ProviderPlatform.ANDROID, ProviderPlatform.DESKTOP),
            baseUrl = "https://repo.example.org",
        )

        val jsonString = generator.generateIndexJson(
            entries = listOf(entry),
            version = 2,
        )

        assertNotNull(jsonString)
        val parsedIndex = json.decodeFromString<ProviderCatalogIndex>(jsonString)
        assertEquals(2, parsedIndex.version)
        assertEquals(1, parsedIndex.providers.size)

        val first = parsedIndex.providers.firstOrNull() ?: error("Expected one provider")
        assertEquals("org.example.community", first.id.value)
        assertEquals("Community Scraper", first.name)
        assertEquals("2.1.0", first.version)
        assertEquals("https://repo.example.org/plugin.zpk", first.androidArtifact?.url)
    }

    @Test
    fun generateEntry_advertisesOnlyAvailablePlatformArtifacts() {
        val entry = generator.generateEntry(
            manifest = sampleManifest,
            zpkFileName = "android-only.zpk",
            zpkBytes = byteArrayOf(1, 2, 3),
            availablePlatforms = setOf(ProviderPlatform.ANDROID),
        )

        assertEquals("android-only.zpk", entry.androidArtifact?.url)
        assertEquals(null, entry.desktopArtifact)
    }

    @Test
    fun generateEntry_rejectsPackagesWithoutAvailablePlatforms() {
        assertFailsWith<IllegalArgumentException> {
            generator.generateEntry(
                manifest = sampleManifest,
                zpkFileName = "unsupported.zpk",
                zpkBytes = byteArrayOf(1),
                availablePlatforms = emptySet(),
            )
        }
    }
}
