package com.pilldev.zenith.domain.model

/**
 * Type-safe Loading-Content-Error modeling.
 * Eliminates illegal multi-flag combinations (e.g. isLoading=true && error!=null)
 * and guarantees exhaustive when-checks at compile time.
 */
public sealed interface LceState<out T> {
    public data object Loading : LceState<Nothing>

    public data class Content<out T>(
        public val data: T
    ) : LceState<T>

    public data class Error(
        public val error: DomainError
    ) : LceState<Nothing>

    public val contentOrNull: T?
        get() = (this as? Content<T>)?.data

    public val isLoading: Boolean
        get() = this is Loading

    public val isError: Boolean
        get() = this is Error
}
