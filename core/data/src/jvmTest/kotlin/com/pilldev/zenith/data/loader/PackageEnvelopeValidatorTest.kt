package com.pilldev.zenith.data.loader

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderId
import okio.Path.Companion.toPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PackageEnvelopeValidatorTest {
    @Test
    fun validateManifest_validManifestReturnsRight() {
        val manifest = PluginManifest(
            id = ProviderId("test.provider"),
            name = "Test Provider",
            version = "1.0.0",
        )

        val result = PackageEnvelopeValidator.validateManifest(manifest)
        assertIs<Either.Right<PluginManifest>>(result)
        assertEquals("test.provider", result.value.id.value)
    }

    @Test
    fun validateManifest_invalidIdReturnsLeftParsingError() {
        val manifest = PluginManifest(
            id = ProviderId("../bad_id"),
            name = "Bad Provider",
            version = "1.0.0",
        )

        val result = PackageEnvelopeValidator.validateManifest(manifest)
        assertIs<Either.Left<DomainError>>(result)
        assertIs<DomainError.Parsing>(result.value)
        assertTrue(result.value.message.contains("Invalid provider id"))
    }

    @Test
    fun isSafeEntryName_validAndInvalidNames() {
        assertTrue(PackageEnvelopeValidator.isSafeEntryName("index.js"))
        assertTrue(PackageEnvelopeValidator.isSafeEntryName("manifest.json"))
        assertTrue(PackageEnvelopeValidator.isSafeEntryName("sub_folder.png"))

        assertTrue(!PackageEnvelopeValidator.isSafeEntryName(""))
        assertTrue(!PackageEnvelopeValidator.isSafeEntryName("."))
        assertTrue(!PackageEnvelopeValidator.isSafeEntryName(".."))
        assertTrue(!PackageEnvelopeValidator.isSafeEntryName("../secret.txt"))
        assertTrue(!PackageEnvelopeValidator.isSafeEntryName("dir/file.txt"))
        assertTrue(!PackageEnvelopeValidator.isSafeEntryName("dir\\file.txt"))
        assertTrue(!PackageEnvelopeValidator.isSafeEntryName("bad\u0000name"))
    }

    @Test
    fun ensurePackageFileExists_failsWhenFileDoesNotExist() {
        val nonExistentPath = "/tmp/does_not_exist_zenith_test.zpk".toPath()
        val result = arrow.core.raise.either {
            with(PackageEnvelopeValidator) {
                ensurePackageFileExists(okio.FileSystem.SYSTEM, nonExistentPath)
            }
        }
        assertIs<Either.Left<DomainError>>(result)
        assertIs<DomainError.Storage>(result.value)
    }

    @Test
    fun ensurePackageSizeBounds_failsWhenExceedingLimit() {
        val temp = java.io.File.createTempFile("zenith_size_test", ".zpk").apply {
            writeBytes(ByteArray(100))
            deleteOnExit()
        }
        val result = arrow.core.raise.either {
            with(PackageEnvelopeValidator) {
                ensurePackageSizeBounds(okio.FileSystem.SYSTEM, temp.absolutePath.toPath(), 50)
            }
        }
        assertIs<Either.Left<DomainError>>(result)
        assertIs<DomainError.Storage>(result.value)
        assertTrue(result.value.message.contains("limit"))
    }

    @Test
    fun ensureArchiveStructure_rejectsDuplicateEntriesAndTooManyEntries() {
        val entries = listOf(
            "/entry1.txt".toPath(),
            "/entry1.txt".toPath(),
        )
        val duplicateResult = arrow.core.raise.either {
            with(PackageEnvelopeValidator) {
                ensureArchiveStructure(okio.FileSystem.SYSTEM, entries, maxEntries = 10)
            }
        }
        assertIs<Either.Left<DomainError>>(duplicateResult)
        assertIs<DomainError.Storage>(duplicateResult.value)
        assertTrue(duplicateResult.value.message.contains("duplicate"))

        val tooManyEntries = (1..15).map { "/entry$it.txt".toPath() }
        val countResult = arrow.core.raise.either {
            with(PackageEnvelopeValidator) {
                ensureArchiveStructure(okio.FileSystem.SYSTEM, tooManyEntries, maxEntries = 10)
            }
        }
        assertIs<Either.Left<DomainError>>(countResult)
        assertIs<DomainError.Storage>(countResult.value)
        assertTrue(countResult.value.message.contains("too many"))
    }

    @Test
    fun ensureSafeEntryName_rejectsUnsafeEntry() {
        val result = arrow.core.raise.either {
            with(PackageEnvelopeValidator) {
                ensureSafeEntryName("../traversal", "test")
            }
        }
        assertIs<Either.Left<DomainError>>(result)
        assertIs<DomainError.Parsing>(result.value)
        assertTrue(result.value.message.contains("Invalid test entry path"))
    }
}
