package com.pilldev.zenith.data.network

public object HostAllowListMatcher {
    public fun isHostAllowed(
        host: String,
        allowedHosts: List<String>,
    ): Boolean {
        if (allowedHosts.isEmpty()) return false
        val normalizedHost = host.trim().lowercase()

        for (pattern in allowedHosts) {
            val normalizedPattern = pattern.trim().lowercase()
            if (normalizedPattern == "*") return true
            if (normalizedPattern == normalizedHost) return true

            if (normalizedPattern.startsWith("*.")) {
                val suffix = normalizedPattern.removePrefix("*.")
                if (normalizedHost == suffix || normalizedHost.endsWith(".$suffix")) {
                    return true
                }
            } else if (normalizedPattern.startsWith(".")) {
                val suffix = normalizedPattern.removePrefix(".")
                if (normalizedHost == suffix || normalizedHost.endsWith(".$suffix")) {
                    return true
                }
            }
        }

        return false
    }
}
