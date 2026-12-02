package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.PluginManifest

public data class InstalledProviderPackage(
    val manifest: PluginManifest,
    val modifiedAtMillis: Long,
)
