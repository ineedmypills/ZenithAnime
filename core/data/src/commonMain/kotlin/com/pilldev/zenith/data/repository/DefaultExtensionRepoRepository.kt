package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
public class DefaultExtensionRepoRepository(
    private val settingsDao: ZenithSettingsDao,
    private val appDispatchers: AppDispatchers,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) : ExtensionRepoRepository {
    private val mutex = Mutex()
    private val _repositories = MutableStateFlow<List<String>>(emptyList())
    override val repositories: StateFlow<List<String>> = _repositories.asStateFlow()

    public companion object {
        private const val KEY_REPOSITORIES = "zenith_extension_repositories"
    }

    init {
        val raw = settingsDao.getString(KEY_REPOSITORIES, "")
        if (raw.isNotBlank()) {
            val list = runCatching {
                json.decodeFromString<List<String>>(raw)
            }.getOrNull()
            _repositories.value = list ?: emptyList()
        } else {
            _repositories.value = emptyList()
        }
    }

    override suspend fun addRepository(url: String): Boolean =
        withContext(appDispatchers.io) {
            val cleanUrl = url.trim()
            if (cleanUrl.isBlank()) return@withContext false
            mutex.withLock {
                val current = _repositories.value
                if (current.contains(cleanUrl)) return@withContext false
                val updated = current + cleanUrl
                settingsDao.putString(KEY_REPOSITORIES, json.encodeToString(updated))
                _repositories.value = updated
                true
            }
        }

    override suspend fun removeRepository(url: String): Boolean =
        withContext(appDispatchers.io) {
            val cleanUrl = url.trim()
            mutex.withLock {
                val current = _repositories.value
                if (!current.contains(cleanUrl)) return@withContext false
                val updated = current - cleanUrl
                settingsDao.putString(KEY_REPOSITORIES, json.encodeToString(updated))
                _repositories.value = updated
                true
            }
        }

    override suspend fun getAllRepositories(): List<String> = _repositories.value
}
