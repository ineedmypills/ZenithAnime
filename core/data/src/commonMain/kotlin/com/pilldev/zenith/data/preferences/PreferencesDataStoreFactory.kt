package com.pilldev.zenith.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.data.filesDir
import com.pilldev.zenith.domain.model.AppPreferences
import kotlinx.coroutines.CoroutineScope
import okio.FileSystem

private val instances = mutableMapOf<String, DataStore<AppPreferences>>()

public fun createPreferencesDataStore(
    platformContext: PlatformContext,
    scope: CoroutineScope,
): DataStore<AppPreferences> {
    val path = platformContext.filesDir / "settings" / "zenith_preferences.json"
    val key = path.normalized().toString()
    return synchronized(instances) {
        instances.getOrPut(key) {
            DataStoreFactory.create(
                storage = OkioStorage(
                    fileSystem = FileSystem.SYSTEM,
                    serializer = AppPreferencesSerializer,
                    producePath = {
                        val parent = path.parent
                        if (parent != null && !FileSystem.SYSTEM.exists(parent)) {
                            FileSystem.SYSTEM.createDirectories(parent)
                        }
                        path
                    },
                ),
                scope = scope,
            )
        }
    }
}
