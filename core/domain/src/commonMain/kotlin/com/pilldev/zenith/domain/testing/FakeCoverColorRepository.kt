package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.repository.CoverColorRepository

public class FakeCoverColorRepository : CoverColorRepository {
    private val storage = mutableMapOf<String, Long>()

    private fun key(
        provider: String,
        url: String,
    ): String = "${provider.lowercase().trim()}|$url"

    override suspend fun getColor(
        provider: String,
        url: String,
    ): Long? = storage[key(provider, url)]

    override suspend fun saveColor(
        provider: String,
        url: String,
        argb: Long,
    ) {
        storage[key(provider, url)] = argb
    }

    override suspend fun getAllColors(): Map<String, Long> = storage.toMap()

    override suspend fun clear() {
        storage.clear()
    }
}
