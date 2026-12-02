package com.pilldev.zenith.domain.repository

public interface CoverColorRepository {
    public suspend fun getColor(
        provider: String,
        url: String,
    ): Long?

    public suspend fun saveColor(
        provider: String,
        url: String,
        argb: Long,
    )

    public suspend fun getAllColors(): Map<String, Long>

    public suspend fun clear()
}
