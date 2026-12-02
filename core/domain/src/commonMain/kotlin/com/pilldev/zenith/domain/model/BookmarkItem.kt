package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable
import kotlin.time.Clock

@Serializable
public data class BookmarkItem(
    val anime: Anime,
    val status: String,
    val updatedAt: Long = Clock.System.now().toEpochMilliseconds(),
) {
    public val bookmarkStatus: BookmarkStatus? get() = BookmarkStatus.fromKey(status)
}
