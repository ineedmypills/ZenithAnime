package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.UserMediaStatus
import kotlinx.serialization.Serializable

@Serializable
public enum class BookmarkStatus(
    public val key: String
) {
    PLANNED("planned"),
    WATCHING("watching"),
    COMPLETED("completed"),
    ON_HOLD("on_hold"),
    DROPPED("dropped");

    public companion object {
        public fun fromKey(key: String?): BookmarkStatus? = if (key == null) null else entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

public fun UserMediaStatus.toBookmarkStatusKey(): String =
    when (this) {
        UserMediaStatus.WATCHING -> BookmarkStatus.WATCHING.key
        UserMediaStatus.PLANNED -> BookmarkStatus.PLANNED.key
        UserMediaStatus.COMPLETED -> BookmarkStatus.COMPLETED.key
        UserMediaStatus.ON_HOLD -> BookmarkStatus.ON_HOLD.key
        UserMediaStatus.DROPPED -> BookmarkStatus.DROPPED.key
    }
