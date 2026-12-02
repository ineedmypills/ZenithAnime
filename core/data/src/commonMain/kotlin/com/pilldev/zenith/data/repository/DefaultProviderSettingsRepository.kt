package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
public class DefaultProviderSettingsRepository(
    private val settingsDao: ZenithSettingsDao,
    private val appDispatchers: AppDispatchers,
) : ProviderSettingsRepository {
    override fun getSetting(
        providerId: ProviderId,
        key: String,
        defaultValue: String?,
    ): String? {
        val value = runBlocking(appDispatchers.io) {
            settingsDao.getProviderSetting(providerId = providerId.value, key = key)
        }
        return if (value.isNullOrBlank()) defaultValue else value
    }

    override fun setSetting(
        providerId: ProviderId,
        key: String,
        value: String?,
    ) {
        runBlocking(appDispatchers.io) {
            if (value == null) {
                settingsDao.deleteProviderSetting(providerId = providerId.value, key = key)
            } else {
                settingsDao.insertProviderSetting(providerId = providerId.value, key = key, value = value)
            }
        }
    }

    override fun observeSetting(
        providerId: ProviderId,
        key: String,
        defaultValue: String?,
    ): Flow<String?> =
        settingsDao
            .observeProviderSetting(providerId = providerId.value, key = key)
            .map { value -> if (value.isNullOrBlank()) defaultValue else value }
            .distinctUntilChanged()
            .flowOn(appDispatchers.io)
}
