package com.pilldev.zenith.data.repository

import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

public interface DownloadNetworkObserver {
    public val isConnected: Flow<Boolean>

    public fun register()

    public fun unregister()
}

public interface DownloadNetworkObserverFactory {
    public fun create(
        scope: CoroutineScope,
        appDispatchers: AppDispatchers,
        onNetworkAvailable: () -> Unit,
    ): DownloadNetworkObserver
}
