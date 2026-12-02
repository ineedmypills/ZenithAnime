package com.pilldev.zenith.data.network

import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.createClientPlugin

public class HostFilterConfig {
    public var providerId: ProviderId = ProviderId("unknown")
    public var allowedHosts: List<String> = emptyList()
}

public class HostAccessDeniedException(
    public val host: String,
    public val providerId: ProviderId,
    public val allowedHosts: List<String>,
) : SecurityException(
        "Access to host '$host' is denied for provider '${providerId.value}'. Allowed hosts: $allowedHosts",
    )

public val HostFilterPlugin: ClientPlugin<HostFilterConfig> =
    createClientPlugin("HostFilterPlugin", ::HostFilterConfig) {
        val providerId = pluginConfig.providerId
        val allowedHosts = pluginConfig.allowedHosts

        onRequest { request, _ ->
            val host = request.url.host
            if (!HostAllowListMatcher.isHostAllowed(host, allowedHosts)) {
                throw HostAccessDeniedException(
                    host = host,
                    providerId = providerId,
                    allowedHosts = allowedHosts,
                )
            }
        }
    }
