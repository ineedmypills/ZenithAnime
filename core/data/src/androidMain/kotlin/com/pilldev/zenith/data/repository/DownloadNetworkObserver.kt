package com.pilldev.zenith.data.repository

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

public class AndroidDownloadNetworkObserverFactory(
    private val context: PlatformContext,
) : DownloadNetworkObserverFactory {
    override fun create(
        scope: CoroutineScope,
        appDispatchers: AppDispatchers,
        onNetworkAvailable: () -> Unit,
    ): DownloadNetworkObserver = AndroidDownloadNetworkObserver(context, scope, appDispatchers, onNetworkAvailable)
}

public class AndroidDownloadNetworkObserver(
    private val context: PlatformContext,
    private val scope: CoroutineScope,
    private val appDispatchers: AppDispatchers,
    private val onNetworkAvailable: () -> Unit,
) : DownloadNetworkObserver {
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    override val isConnected: Flow<Boolean> = MutableStateFlow(true)

    override fun register() {
        val connectivityManager =
            context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return

        val callback =
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch(appDispatchers.io) {
                        onNetworkAvailable()
                    }
                }
            }
        networkCallback = callback

        val request =
            NetworkRequest
                .Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

        runCatching {
            connectivityManager.registerNetworkCallback(request, callback)
        }.let { }
    }

    override fun unregister() {
        val connectivityManager =
            context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        networkCallback?.let {
            runCatching { connectivityManager.unregisterNetworkCallback(it) }.let { }
        }
    }
}
