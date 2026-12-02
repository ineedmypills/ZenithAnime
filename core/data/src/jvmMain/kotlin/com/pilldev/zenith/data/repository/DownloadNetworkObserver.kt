package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

public class JvmDownloadNetworkObserverFactory : DownloadNetworkObserverFactory {
    override fun create(
        scope: CoroutineScope,
        appDispatchers: AppDispatchers,
        onNetworkAvailable: () -> Unit,
    ): DownloadNetworkObserver = JvmDownloadNetworkObserver(onNetworkAvailable)
}

public class JvmDownloadNetworkObserver(
    private val onNetworkAvailable: () -> Unit,
) : DownloadNetworkObserver {
    override val isConnected: Flow<Boolean> = flowOf(true)

    override fun register() {
        onNetworkAvailable()
    }

    override fun unregister() {}
}
