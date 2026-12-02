package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.ConnectivityResult
import com.pilldev.zenith.domain.repository.NetworkDiagnosticsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeNetworkDiagnosticsRepository(
    initialStatuses: Map<String, ConnectivityResult> = mapOf("SampleProvider" to ConnectivityResult.Success(50L)),
) : NetworkDiagnosticsRepository {
    private val _providerStatuses = MutableStateFlow(initialStatuses)
    override val providerStatuses: StateFlow<Map<String, ConnectivityResult>> = _providerStatuses.asStateFlow()

    override suspend fun checkProviderStatus(
        providerId: String,
        url: String,
    ) {
        val current = _providerStatuses.value.toMutableMap()
        current[providerId] = ConnectivityResult.Success(42L)
        _providerStatuses.value = current
    }

    override fun resetStatuses() {
        _providerStatuses.value = emptyMap()
    }
}
