package com.pilldev.zenith.data.sync

import com.pilldev.zenith.domain.model.SyncBookmarkItem
import com.pilldev.zenith.domain.model.SyncExtensionState
import com.pilldev.zenith.domain.model.SyncHistoryItem
import com.pilldev.zenith.domain.model.SyncLibrary
import com.pilldev.zenith.domain.model.SyncProviderPackage
import com.pilldev.zenith.domain.model.ZenithSyncBundle

public object SyncBundleMerger {
    public fun merge(
        local: ZenithSyncBundle,
        remote: ZenithSyncBundle,
    ): ZenithSyncBundle {
        val mergedTimestamp = maxOf(local.timestamp, remote.timestamp)

        val mergedBookmarks = mergeBookmarks(local.library.bookmarks, remote.library.bookmarks)
        val mergedCustomLists = mergeCustomLists(local.library.customLists, remote.library.customLists)
        val mergedLibrary = SyncLibrary(bookmarks = mergedBookmarks, customLists = mergedCustomLists)

        val mergedHistory = mergeHistory(local.history, remote.history)

        val mergedAppSettings = if (remote.appSettings.updatedAt > local.appSettings.updatedAt) {
            remote.appSettings
        } else {
            local.appSettings
        }

        val mergedRepos = (local.extensionRepositories + remote.extensionRepositories).distinct()

        val mergedActiveProviders = (local.extensionState.activeProviders + remote.extensionState.activeProviders).distinct()
        val mergedProviderSettings = mergeProviderSettings(
            local.extensionState.providerSettings,
            remote.extensionState.providerSettings,
        )
        val mergedProviderPackages = mergeProviderPackages(
            local.extensionState.providerPackages,
            remote.extensionState.providerPackages,
        )
        val mergedExtensionState = SyncExtensionState(
            activeProviders = mergedActiveProviders,
            providerSettings = mergedProviderSettings,
            providerPackages = mergedProviderPackages,
        )

        return ZenithSyncBundle(
            version = maxOf(local.version, remote.version),
            timestamp = mergedTimestamp,
            deviceId = local.deviceId ?: remote.deviceId,
            library = mergedLibrary,
            history = mergedHistory,
            appSettings = mergedAppSettings,
            extensionRepositories = mergedRepos,
            extensionState = mergedExtensionState,
        )
    }

    private fun mergeBookmarks(
        local: List<SyncBookmarkItem>,
        remote: List<SyncBookmarkItem>,
    ): List<SyncBookmarkItem> {
        val map = local.associateBy { it.mediaId }.toMutableMap()
        for (item in remote) {
            val existing = map[item.mediaId]
            if (existing == null || item.updatedAt > existing.updatedAt) {
                map[item.mediaId] = item
            }
        }
        return map.values.toList()
    }

    private fun mergeCustomLists(
        local: Map<String, List<String>>,
        remote: Map<String, List<String>>,
    ): Map<String, List<String>> {
        val result = local.toMutableMap()
        for ((key, remoteList) in remote) {
            val localList = result[key] ?: emptyList()
            result[key] = (localList + remoteList).distinct()
        }
        return result
    }

    private fun mergeHistory(
        local: List<SyncHistoryItem>,
        remote: List<SyncHistoryItem>,
    ): List<SyncHistoryItem> {
        val map = local.associateBy { "${it.mediaId}_${it.episodeNumber}" }.toMutableMap()
        for (item in remote) {
            val key = "${item.mediaId}_${item.episodeNumber}"
            val existing = map[key]
            if (existing == null) {
                map[key] = item
            } else {
                val winner = if (item.timestamp > existing.timestamp) item else existing
                val isCompleted = item.isCompleted || existing.isCompleted
                val maxPosition = maxOf(item.position, existing.position)
                map[key] = winner.copy(isCompleted = isCompleted, position = maxPosition)
            }
        }
        return map.values.toList()
    }

    private fun mergeProviderSettings(
        local: Map<String, Map<String, String>>,
        remote: Map<String, Map<String, String>>,
    ): Map<String, Map<String, String>> {
        val result = local.mapValues { it.value.toMutableMap() }.toMutableMap()
        for ((providerId, remoteSettings) in remote) {
            val localSettings = result.getOrPut(providerId) { mutableMapOf() }
            for ((key, value) in remoteSettings) {
                localSettings[key] = value
            }
        }
        return result
    }

    private fun mergeProviderPackages(
        local: List<SyncProviderPackage>,
        remote: List<SyncProviderPackage>,
    ): List<SyncProviderPackage> {
        val result = local.associateBy { it.providerId }.toMutableMap()
        for (remotePackage in remote) {
            val localPackage = result[remotePackage.providerId]
            if (localPackage == null || remotePackage.modifiedAtMillis > localPackage.modifiedAtMillis) {
                result[remotePackage.providerId] = remotePackage
            }
        }
        return result.values.toList()
    }

    public fun mergeWatchHistory(
        local: List<com.pilldev.zenith.domain.model.WatchHistoryDto>,
        remote: List<com.pilldev.zenith.domain.model.WatchHistoryDto>,
    ): List<com.pilldev.zenith.domain.model.WatchHistoryDto> {
        val map = local.associateBy { "${it.animeId}_${it.episodeNumber}" }.toMutableMap()
        for (remoteItem in remote) {
            val key = "${remoteItem.animeId}_${remoteItem.episodeNumber}"
            val localItem = map[key]
            if (localItem == null || remoteItem.timestamp > localItem.timestamp) {
                map[key] = remoteItem
            }
        }
        return map.values.toList()
    }
}
