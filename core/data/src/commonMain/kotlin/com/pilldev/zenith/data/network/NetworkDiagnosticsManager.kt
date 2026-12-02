package com.pilldev.zenith.data.network

import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.ConnectivityResult
import com.pilldev.zenith.domain.repository.NetworkDiagnosticsRepository
import io.ktor.client.request.request
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

@AppScope
class NetworkDiagnosticsManager
    @Inject
    constructor(
        private val bootstrapClient: com.pilldev.zenith.di.BootstrapHttpClient,
        private val appDispatchers: com.pilldev.zenith.domain.repository.AppDispatchers,
    ) : NetworkDiagnosticsRepository {
        private val _providerStatuses = MutableStateFlow<Map<String, ConnectivityResult>>(emptyMap())
        override val providerStatuses: StateFlow<Map<String, ConnectivityResult>> = _providerStatuses

        override suspend fun checkProviderStatus(
            providerId: String,
            url: String,
        ): Unit =
            withContext(
                appDispatchers.io,
            ) {
                val current = _providerStatuses.value.toMutableMap()
                current[providerId] = ConnectivityResult.Loading
                _providerStatuses.value = current

                try {
                    val start = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds()
                    val response =
                        bootstrapClient.request(url) {
                            method = HttpMethod.Head
                        }
                    val ping = kotlin.time.Clock.System
                        .now()
                        .toEpochMilliseconds() - start
                    val statusCode = response.status.value
                    val result =
                        if (statusCode in 200..299 || statusCode in listOf(400, 401, 403, 404, 405, 500)) {
                            ConnectivityResult.Success(ping)
                        } else {
                            ConnectivityResult.Error(NetworkErrorExplainer.explainHttpStatus(statusCode))
                        }
                    updateProviderStatus(providerId, result)
                } catch (e: Exception) {
                    val explanation = NetworkErrorExplainer.explain(e)
                    co.touchlab.kermit.Logger
                        .withTag("ZenithDiagnostics")
                        .w { "Provider $providerId check failed: $explanation (${e.message}) URL: $url" }
                    updateProviderStatus(providerId, ConnectivityResult.Error(explanation))
                }
            }

        private fun updateProviderStatus(
            id: String,
            result: ConnectivityResult,
        ) {
            val current = _providerStatuses.value.toMutableMap()
            current[id] = result
            _providerStatuses.value = current
        }

        override fun resetStatuses() {
            _providerStatuses.value = emptyMap()
        }
    }
