package com.pilldev.zenith.domain.model

/** Represents the outcome of a network/connectivity check. Lives in domain so both
 * [core:data] (NetworkDiagnosticsManager) and [core:ui] (ZenithStatusBadge) can reference it
 * without creating a circular module dependency. */
sealed class ConnectivityResult {
    object Idle : ConnectivityResult()

    object Loading : ConnectivityResult()

    data class Success(
        val pingMs: Long,
    ) : ConnectivityResult()

    data class Error(
        val message: String? = null,
    ) : ConnectivityResult()
}
