package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.ConnectivityResult
import kotlinx.coroutines.flow.StateFlow

interface NetworkDiagnosticsRepository {
    val providerStatuses: StateFlow<Map<String, ConnectivityResult>>

    suspend fun checkProviderStatus(
        providerId: String,
        url: String,
    )

    fun resetStatuses()
}
