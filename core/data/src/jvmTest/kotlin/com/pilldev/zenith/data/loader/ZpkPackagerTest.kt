package com.pilldev.zenith.data.loader

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.provider.model.PluginArtifactEntry
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.SettingType
import okio.Path.Companion.toPath
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

class ZpkPackagerTest {
    private val packager = ZpkPackager()
    private val parser = ZpkPackageParser()

    private val sampleManifest = PluginManifest(
        id = ProviderId("org.example.test"),
        name = "Test Provider",
        version = "0.1.0",
        capabilities = setOf(ProviderCapability.MEDIA_SOURCE, ProviderCapability.CATALOG),
        entry = PluginArtifactEntry(js = "index.js"),
        entrypoint = "index.js",
        settings = "settings.json",
        icon = "icon.png",
    )

    @Test
    fun pack_withoutSigningMaterial_createsInstallableUnsignedPackage() {
        val jsBytes = "globalThis.__zenith_provider = {};".encodeToByteArray()
        val settingsJson = """{"enable_cache": true}"""
        val packageBytes = packager
            .pack(
                manifest = sampleManifest,
                jsBytes = jsBytes,
                settingsJson = settingsJson,
            ).getOrNull() ?: error("Unsigned package creation failed")

        val entryNames = ZipInputStream(ByteArrayInputStream(packageBytes)).use { input ->
            buildList {
                while (true) add(input.nextEntry?.name ?: break)
            }
        }
        assertTrue("signature.sig" !in entryNames)

        val packageFile = File.createTempFile("unsigned_provider", ".zpk").apply {
            writeBytes(packageBytes)
            deleteOnExit()
        }
        val parsed = parser.parse(packageFile.absolutePath.toPath()).getOrNull()
            ?: error("Unsigned package parsing failed")

        assertEquals(sampleManifest.id, parsed.manifest.id)
        assertEquals("index.js", parsed.binaryName)
        assertArrayEquals(jsBytes, parsed.binaryBytes)
        assertEquals(settingsJson, parsed.rawSettingsJson)
    }

    @Test
    fun parse_portablePackageWithForbiddenJar_returnsSecurityError() {
        val packageBytes = packager
            .pack(
                manifest = sampleManifest,
                jarBytes = "jar bytecode".encodeToByteArray(),
                jsBytes = "globalThis.__zenith_provider = {};".encodeToByteArray(),
            ).getOrNull() ?: error("Package creation failed")
        val packageFile = File.createTempFile("forbidden_jar", ".zpk").apply {
            writeBytes(packageBytes)
            deleteOnExit()
        }

        val result = parser.parse(packageFile.absolutePath.toPath())

        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Security)
    }

    @Test
    fun parse_settingsSchemaPopulatesManifestForWorkerBroker() {
        val settingsJson =
            """
            {
              "items": [
                {
                  "type": "text",
                  "key": "api_token",
                  "title": "API Token",
                  "isSecret": true,
                  "defaultValue": ""
                },
                {
                  "type": "Toggle",
                  "key": "enabled",
                  "title": "Enabled",
                  "defaultValue": true
                },
                {
                  "type": "SELECT",
                  "key": "quality",
                  "label": "Quality",
                  "options": ["720p", "1080p"],
                  "defaultValue": "1080p"
                },
                {
                  "type": "MirrorList",
                  "key": "mirror",
                  "title": "API Mirror",
                  "default": "https://api.example.com",
                  "mirrors": ["https://api.example.com", "https://mirror.example.com"]
                },
                {
                  "type": "Action",
                  "id": "ping",
                  "title": "Test Connection"
                }
              ]
            }
            """.trimIndent()
        val packageBytes = packager
            .pack(manifest = sampleManifest, jsBytes = "1;".encodeToByteArray(), settingsJson = settingsJson)
            .getOrNull() ?: error("Package creation failed")
        val packageFile = File.createTempFile("settings_schema", ".zpk").apply {
            writeBytes(packageBytes)
            deleteOnExit()
        }

        val parsed = parser.parse(packageFile.absolutePath.toPath()).getOrNull()
            ?: error("Package parsing failed")
        val specs = parsed.manifest.settingsSchema.associateBy { it.key }

        assertEquals(SettingType.PASSWORD, specs["api_token"]?.type)
        assertEquals(SettingType.BOOLEAN, specs["enabled"]?.type)
        assertEquals("true", specs["enabled"]?.defaultValue)
        assertEquals(SettingType.SELECT, specs["quality"]?.type)
        assertEquals(listOf("720p", "1080p"), specs["quality"]?.options)
        assertEquals("1080p", specs["quality"]?.defaultValue)
        assertEquals(SettingType.MIRROR_LIST, specs["mirror"]?.type)
        assertEquals("https://api.example.com", specs["mirror"]?.defaultValue)
        assertEquals(listOf("https://api.example.com", "https://mirror.example.com"), specs["mirror"]?.defaultMirrors)
        assertEquals(SettingType.ACTION, specs["ping"]?.type)
        assertEquals("ping", specs["ping"]?.actionId)
        assertEquals(2, parsed.manifest.mirrors.size)
    }

    @Test
    fun parse_invalidSettingsSchema_returnsParsingError() {
        val packageBytes = packager
            .pack(
                manifest = sampleManifest,
                jsBytes = "1;".encodeToByteArray(),
                settingsJson = """[{"type":"text","key":"invalid key"}]""",
            ).getOrNull() ?: error("Package creation failed")
        val packageFile = File.createTempFile("invalid_settings_schema", ".zpk").apply {
            writeBytes(packageBytes)
            deleteOnExit()
        }

        val result = parser.parse(packageFile.absolutePath.toPath())

        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Parsing)
    }

    @Test
    fun pack_withoutExecutable_rejectsPackage() {
        val result = packager.pack(manifest = sampleManifest)

        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Security)
    }

    @Test
    fun packToFile_writesUnsignedPackage() {
        val tempDir = File.createTempFile("zpk_output", "").apply {
            delete()
            mkdir()
            deleteOnExit()
        }
        val jsFile = File(tempDir, "index.js").apply {
            writeBytes("globalThis.__zenith_provider = {};".encodeToByteArray())
        }
        val outputFile = File(tempDir, "provider.zpk")

        val result = packager.packToFile(
            outputPath = outputFile.absolutePath.toPath(),
            manifest = sampleManifest,
            jsPath = jsFile.absolutePath.toPath(),
        )

        assertTrue(result is Either.Right)
        val parsed = parser.parse(outputFile.absolutePath.toPath()).getOrNull()
        assertEquals(sampleManifest.id, parsed?.manifest?.id)
    }

    @Test
    fun parse_oversizedSettingsEntry_returnsStorageError() {
        val packageBytes = packager
            .pack(
                manifest = sampleManifest,
                jsBytes = "1;".encodeToByteArray(),
                settingsJson = "x".repeat(256 * 1024 + 1),
            ).getOrNull() ?: error("Package creation failed")
        val packageFile = File.createTempFile("oversized_settings", ".zpk").apply {
            writeBytes(packageBytes)
            deleteOnExit()
        }

        val result = parser.parse(packageFile.absolutePath.toPath())

        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Storage)
    }
}
