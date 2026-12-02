package com.pilldev.zenith.data

import androidx.datastore.core.DataStore
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.repository.PlayerSettingsRepositoryImpl
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.AppPreferences
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.model.VapourSynthEnvironmentProber
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import me.tatarka.inject.annotations.Inject

@AppScope
open class PlayerSettingsManager
    @Inject
    constructor(
        dataStore: DataStore<AppPreferences>,
        watchHistoryDao: ZenithWatchHistoryDao,
        themeSettingsDelegateLazy: () -> ThemeSettingsDelegate,
        googleDriveManagerLazy: () -> GoogleDriveManager,
        applicationScope: CoroutineScope,
        appDispatchers: AppDispatchers,
        vapourSynthProber: VapourSynthEnvironmentProber? = null,
    ) : PlayerSettingsRepositoryImpl(
            dataStore = dataStore,
            watchHistoryDao = watchHistoryDao,
            themeSettingsDelegateLazy = themeSettingsDelegateLazy,
            googleDriveManagerLazy = googleDriveManagerLazy,
            applicationScope = applicationScope,
            appDispatchers = appDispatchers,
            vapourSynthProber = vapourSynthProber,
        )
