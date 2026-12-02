package com.pilldev.zenith.data.sync

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.SyncAppSettings
import com.pilldev.zenith.domain.model.SyncBookmarkItem
import com.pilldev.zenith.domain.model.SyncExtensionState
import com.pilldev.zenith.domain.model.SyncHistoryItem
import com.pilldev.zenith.domain.model.SyncLibrary
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSyncBundleCodecTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }
    private val codec = DefaultSyncBundleCodec(json)

    @Test
    fun encodeAndDecode_roundtrip_preservesAllBundleData() =
        runTest {
            val bundle = ZenithSyncBundle(
                version = 1,
                timestamp = 1700000000000L,
                deviceId = "test-device-uuid",
                library = SyncLibrary(
                    bookmarks = listOf(
                        SyncBookmarkItem(
                            mediaId = "54856",
                            status = "watching",
                            animeJson = """{"id":54856,"name":"Horimiya"}""",
                            updatedAt = 1699999999000L,
                        ),
                    ),
                    customLists = mapOf("favorites" to listOf("54856", "37779")),
                ),
                history = listOf(
                    SyncHistoryItem(
                        mediaId = "54856",
                        episodeNumber = 1,
                        position = 120_000L,
                        duration = 1400_000L,
                        timestamp = 1699999999000L,
                        isCompleted = false,
                    ),
                ),
                appSettings = SyncAppSettings(
                    playerSettings = com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository().getSettingsAsDto().copy(
                        themeMode = "PURPLE",
                        updatedAt = 1699999999000L,
                    ),
                    updatedAt = 1699999999000L,
                ),
                extensionRepositories = listOf(
                    "https://example.com/sync-repo/index.json",
                ),
                extensionState = SyncExtensionState(
                    activeProviders = listOf("provider_a", "provider_c"),
                    providerSettings = mapOf(
                        "provider_a" to mapOf("token" to "secret_token_123"),
                    ),
                ),
            )

            val encoded = codec.encode(bundle)
            assertTrue(encoded.size > 2)
            // Verify Gzip magic numbers: 0x1f, 0x8b
            assertEquals(0x1f.toByte(), encoded[0])
            assertEquals(0x8b.toByte(), encoded[1])

            val decodedResult = codec.decode(encoded)
            assertTrue(decodedResult is Either.Right)

            val decoded = (decodedResult as Either.Right).value
            assertEquals(bundle.version, decoded.version)
            assertEquals(bundle.timestamp, decoded.timestamp)
            assertEquals(bundle.deviceId, decoded.deviceId)
            assertEquals(bundle.library.bookmarks.size, decoded.library.bookmarks.size)
            assertEquals(
                bundle.library.bookmarks
                    .firstOrNull()
                    ?.mediaId,
                decoded.library.bookmarks
                    .firstOrNull()
                    ?.mediaId
            )
            assertEquals(bundle.library.customLists, decoded.library.customLists)
            assertEquals(bundle.history.size, decoded.history.size)
            assertEquals(bundle.history.firstOrNull()?.position, decoded.history.firstOrNull()?.position)
            assertEquals(bundle.appSettings.playerSettings?.themeMode, decoded.appSettings.playerSettings?.themeMode)
            assertEquals(bundle.extensionRepositories.size, decoded.extensionRepositories.size)
            assertEquals(bundle.extensionState.activeProviders, decoded.extensionState.activeProviders)
            assertEquals(bundle.extensionState.providerSettings, decoded.extensionState.providerSettings)
        }

    @Test
    fun decode_emptyByteArray_returnsParsingError() {
        val result = codec.decode(ByteArray(0))
        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Parsing)
    }

    @Test
    fun decode_corruptedGzipData_returnsParsingError() {
        val corruptedBytes = "definitely not gzip compressed bytes".encodeToByteArray()
        val result = codec.decode(corruptedBytes)
        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Parsing)
    }

    @Test
    fun decode_validGzipInvalidJson_returnsParsingError() {
        val nonJsonBytes = GzipCompression.compress("invalid json {[[[".encodeToByteArray())
        val result = codec.decode(nonJsonBytes)
        assertTrue(result is Either.Left)
        assertTrue((result as Either.Left).value is DomainError.Parsing)
    }
}
