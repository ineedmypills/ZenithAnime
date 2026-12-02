package com.pilldev.zenith.domain.repository

import com.pilldev.zenith.domain.model.NetworkPreferences
import kotlinx.coroutines.flow.StateFlow

public interface NetworkSettingsRepository {
    public val networkPreferences: StateFlow<NetworkPreferences>

    public val userAgent: StateFlow<String>
    public val proxyEnabled: StateFlow<Boolean>
    public val proxyHost: StateFlow<String>
    public val proxyPort: StateFlow<Int>
    public val proxyUsername: StateFlow<String>
    public val proxyPassword: StateFlow<String>
    public val proxyType: StateFlow<String>

    public fun updateNetwork(transform: (NetworkPreferences) -> NetworkPreferences)

    public fun setUserAgent(ua: String)

    public fun setProxyEnabled(enabled: Boolean)

    public fun setProxyHost(host: String)

    public fun setProxyPort(port: Int)

    public fun setProxyCredentials(
        username: String,
        password: String,
    )

    public fun setProxyType(type: String)
}
