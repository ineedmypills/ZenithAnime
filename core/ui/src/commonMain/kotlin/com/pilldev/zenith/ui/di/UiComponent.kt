package com.pilldev.zenith.ui.di

import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.PlatformInfoProvider
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.CoverColorRepository
import com.pilldev.zenith.ui.DefaultPlatformInfoProvider
import com.pilldev.zenith.ui.haptic.HapticFeedbackManager
import com.pilldev.zenith.ui.permission.NotificationPermissionManager
import com.pilldev.zenith.ui.system.SystemStatusManager
import com.pilldev.zenith.ui.theme.CoverColorCalculator
import com.pilldev.zenith.ui.theme.PaletteCache
import me.tatarka.inject.annotations.Provides

public interface UiComponent {
    public val systemStatusManager: SystemStatusManager
    public val notificationPermissionManager: NotificationPermissionManager
    public val hapticFeedbackManager: HapticFeedbackManager
    public val paletteCache: PaletteCache
    public val platformInfoProvider: PlatformInfoProvider

    @Provides
    @AppScope
    public fun providePlatformInfoProvider(): PlatformInfoProvider = DefaultPlatformInfoProvider

    @Provides
    @AppScope
    public fun provideStoreFactory(): StoreFactory = DefaultStoreFactory()

    @Provides
    @AppScope
    public fun providePaletteCache(
        coverColorCalculator: CoverColorCalculator,
        coverColorRepository: CoverColorRepository,
        appDispatchers: AppDispatchers,
    ): PaletteCache =
        PaletteCache(
            colorCalculator = coverColorCalculator,
            coverColorRepository = coverColorRepository,
            appDispatchers = appDispatchers,
        )
}
