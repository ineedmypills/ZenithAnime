package com.pilldev.zenith.data.network

import com.pilldev.zenith.domain.model.ConnectivityResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class NetworkDiagnosticsManagerTest {
    private lateinit var networkDiagnosticsManager: NetworkDiagnosticsManager
    private val bootstrapClient = HttpClient(OkHttp)

    @Before
    fun setup() {
        val testDispatchers =
            object : com.pilldev.zenith.domain.repository.AppDispatchers {
                override val main = kotlinx.coroutines.Dispatchers.Unconfined
                override val io = kotlinx.coroutines.Dispatchers.Unconfined
                override val default = kotlinx.coroutines.Dispatchers.Unconfined
                override val unconfined = kotlinx.coroutines.Dispatchers.Unconfined
            }
        networkDiagnosticsManager = NetworkDiagnosticsManager(bootstrapClient, testDispatchers)
    }

    @Test
    fun checkProviderStatus_handlesNetworkFailureGracefully() =
        runTest {
            val testUrl = "http://127.0.0.1:65534"
            networkDiagnosticsManager.checkProviderStatus("example", testUrl)

            val status = networkDiagnosticsManager.providerStatuses.value["example"]
            assert(status is ConnectivityResult.Error)
        }
}
