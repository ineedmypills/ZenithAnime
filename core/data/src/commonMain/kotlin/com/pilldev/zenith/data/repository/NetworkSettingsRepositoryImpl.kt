package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.preferences.PreferencesStore
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.domain.model.NetworkPreferences
import com.pilldev.zenith.domain.repository.NetworkSettingsRepository
import kotlinx.coroutines.flow.StateFlow

public class NetworkSettingsRepositoryImpl(
    private val store: PreferencesStore,
) : NetworkSettingsRepository {
    override val networkPreferences: StateFlow<NetworkPreferences> = store.preferences.mapState { it.network }
    override val userAgent: StateFlow<String> = store.preferences.mapState { it.network.userAgent }
    override val proxyEnabled: StateFlow<Boolean> = store.preferences.mapState { it.network.proxyEnabled }
    override val proxyHost: StateFlow<String> = store.preferences.mapState { it.network.proxyHost }
    override val proxyPort: StateFlow<Int> = store.preferences.mapState { it.network.proxyPort }
    override val proxyUsername: StateFlow<String> = store.preferences.mapState { it.network.proxyUsername }
    override val proxyPassword: StateFlow<String> = store.preferences.mapState { it.network.proxyPassword }
    override val proxyType: StateFlow<String> = store.preferences.mapState { it.network.proxyType }

    override fun updateNetwork(transform: (NetworkPreferences) -> NetworkPreferences) {
        store.updatePreferences { it.copy(network = transform(it.network)) }
    }

    override fun setUserAgent(ua: String) = updateNetwork { it.copy(userAgent = ua) }

    override fun setProxyEnabled(enabled: Boolean) = updateNetwork { it.copy(proxyEnabled = enabled) }

    override fun setProxyHost(host: String) = updateNetwork { it.copy(proxyHost = host) }

    override fun setProxyPort(port: Int) = updateNetwork { it.copy(proxyPort = port) }

    override fun setProxyCredentials(
        username: String,
        password: String,
    ) = updateNetwork {
        it.copy(proxyUsername = username, proxyPassword = password)
    }

    override fun setProxyType(type: String) = updateNetwork { it.copy(proxyType = type) }
}
