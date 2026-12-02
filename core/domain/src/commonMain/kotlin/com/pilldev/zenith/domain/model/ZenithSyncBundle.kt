package com.pilldev.zenith.domain.model

import kotlinx.serialization.Serializable

@Serializable
public data class SyncBookmarkItem(
    val mediaId: String,
    val status: String,
    val animeJson: String,
    val updatedAt: Long = 0L,
)

@Serializable
public data class SyncLibrary(
    val bookmarks: List<SyncBookmarkItem> = emptyList(),
    val customLists: Map<String, List<String>> = emptyMap(),
)

@Serializable
public data class SyncHistoryItem(
    val mediaId: String,
    val episodeNumber: Int,
    val position: Long,
    val duration: Long,
    val timestamp: Long,
    val isCompleted: Boolean = false,
)

@Serializable
public data class SyncAppSettings(
    val playerSettings: SettingsDto? = null,
    val themeMode: String = "dark",
    val isAmoled: Boolean = false,
    val isBlurEnabled: Boolean = true,
    val customPreferences: Map<String, String> = emptyMap(),
    val updatedAt: Long = 0L,
)

@Serializable
public data class SyncExtensionState(
    val activeProviders: List<String> = emptyList(),
    val providerSettings: Map<String, Map<String, String>> = emptyMap(),
    val providerPackages: List<SyncProviderPackage> = emptyList(),
)

@Serializable
public data class SyncProviderPackage(
    val providerId: String,
    val sha256: String,
    val modifiedAtMillis: Long,
    val payloadBase64: String,
)

@Serializable
public data class ZenithSyncBundle(
    val version: Int = 1,
    val timestamp: Long,
    val deviceId: String? = null,
    val library: SyncLibrary = SyncLibrary(),
    val history: List<SyncHistoryItem> = emptyList(),
    val appSettings: SyncAppSettings = SyncAppSettings(),
    val extensionRepositories: List<String> = emptyList(),
    val extensionState: SyncExtensionState = SyncExtensionState(),
)
