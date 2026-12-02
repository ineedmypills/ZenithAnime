package com.pilldev.zenith.domain.model

public interface PlatformInfoProvider {
    public val platform: AppPlatform

    public fun getRunningPlatformName(): String
}
