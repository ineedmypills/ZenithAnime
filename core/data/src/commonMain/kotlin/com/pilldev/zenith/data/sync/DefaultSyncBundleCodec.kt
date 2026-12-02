package com.pilldev.zenith.data.sync

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.SyncBundleCodec
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject

private const val MAX_SYNC_BUNDLE_BYTES = 256L * 1024 * 1024

@Inject
public class DefaultSyncBundleCodec(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    },
) : SyncBundleCodec {
    private val logger = Logger.withTag("SyncBundleCodec")

    override fun encode(bundle: ZenithSyncBundle): ByteArray {
        val jsonString = json.encodeToString(ZenithSyncBundle.serializer(), bundle)
        val rawBytes = jsonString.encodeToByteArray()
        return GzipCompression.compress(rawBytes)
    }

    override fun decode(compressedBytes: ByteArray): Either<DomainError, ZenithSyncBundle> {
        return try {
            if (compressedBytes.isEmpty()) {
                return DomainError.Parsing("Empty sync bundle payload").left()
            }
            if (compressedBytes.size > MAX_SYNC_BUNDLE_BYTES) {
                return DomainError.Storage("Google Drive sync bundle exceeds the 256 MiB compressed size limit").left()
            }
            val decompressedBytes = GzipCompression.decompress(compressedBytes, MAX_SYNC_BUNDLE_BYTES)
            val jsonString = decompressedBytes.decodeToString()
            val bundle = json.decodeFromString(ZenithSyncBundle.serializer(), jsonString)
            bundle.right()
        } catch (e: Exception) {
            logger.e(e) { "Failed to decode and decompress ZenithSyncBundle" }
            DomainError.Parsing("Failed to decompress sync bundle: ${e.message}", e).left()
        }
    }
}
