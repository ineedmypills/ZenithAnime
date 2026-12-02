package com.pilldev.zenith.domain.model

import arrow.core.Either

public interface SyncBundleCodec {
    public fun encode(bundle: ZenithSyncBundle): ByteArray

    public fun decode(compressedBytes: ByteArray): Either<DomainError, ZenithSyncBundle>
}
