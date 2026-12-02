package com.pilldev.zenith.data

import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.service.LauncherIconManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.tatarka.inject.annotations.Inject

@AppScope
class ThemeManager
    @Inject
    constructor(
        private val launcherIconManager: LauncherIconManager,
        private val settingsDao: ZenithSettingsDao,
        private val playerSettingsManagerLazy: () -> PlayerSettingsManager,
        private val appDispatchers: AppDispatchers,
    ) : ThemeSettingsDelegate {
        private companion object {
            private const val THEME_MODE = "theme_mode_v2"
            private const val AMOLED_MODE = "amoled_mode"
            private const val DARK_MODE_CONFIG = "dark_mode_config"
            private const val IS_ONBOARDED = "is_onboarded"
            private const val IS_IMMERSIVE_MODE = "is_immersive_mode"
            private const val APP_ICON = "app_icon"
            private const val IS_BLUR_ENABLED = "is_blur_enabled"
            private const val IS_BLUR_PANELS = "is_blur_panels"
            private const val IS_BLUR_CARDS = "is_blur_cards"
            private const val IS_BLUR_DETAILS = "is_blur_details"
            private const val IS_DYNAMIC_ICON_COLOR = "is_dynamic_icon_color"
        }

        private val scope = CoroutineScope(SupervisorJob() + appDispatchers.main)

        private val _isReady = MutableStateFlow(false)
        override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

        private val _themeMode = MutableStateFlow(ThemeMode.ZENITH)
        override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

        private val _isAmoledMode = MutableStateFlow(false)
        override val isAmoledMode: StateFlow<Boolean> = _isAmoledMode.asStateFlow()

        private val _darkModeConfig = MutableStateFlow(DarkModeConfig.SYSTEM)
        override val darkModeConfig: StateFlow<DarkModeConfig> = _darkModeConfig.asStateFlow()

        private val _isOnboarded = MutableStateFlow(false)
        override val isOnboarded: StateFlow<Boolean> = _isOnboarded.asStateFlow()

        private val _isImmersiveModeEnabled = MutableStateFlow(false)
        override val isImmersiveModeEnabled: StateFlow<Boolean> = _isImmersiveModeEnabled.asStateFlow()

        private val _appIcon = MutableStateFlow("primary")
        override val appIcon: StateFlow<String> = _appIcon.asStateFlow()

        private val _isBlurEnabled = MutableStateFlow(true)
        override val isBlurEnabled: StateFlow<Boolean> = _isBlurEnabled.asStateFlow()

        private val _isBlurPanelsEnabled = MutableStateFlow(true)
        override val isBlurPanelsEnabled: StateFlow<Boolean> = _isBlurPanelsEnabled.asStateFlow()

        private val _isBlurCardsEnabled = MutableStateFlow(true)
        override val isBlurCardsEnabled: StateFlow<Boolean> = _isBlurCardsEnabled.asStateFlow()

        private val _isBlurDetailsEnabled = MutableStateFlow(true)
        override val isBlurDetailsEnabled: StateFlow<Boolean> = _isBlurDetailsEnabled.asStateFlow()

        private val _isDynamicIconColorEnabled = MutableStateFlow(true)
        override val isDynamicIconColorEnabled: StateFlow<Boolean> = _isDynamicIconColorEnabled.asStateFlow()

        init {
            scope.launch(appDispatchers.io) {
                try {
                    loadSettingsFromDao()
                    _isReady.value = true

                    settingsDao.observeAllSettings().collect {
                        loadSettingsFromDao()
                    }
                } catch (e: Exception) {
                    co.touchlab.kermit.Logger
                        .e(e) { "ThemeManager: Error loading settings" }
                    _isReady.value = true
                }
            }
        }

        private fun loadSettingsFromDao() {
            val savedMode = settingsDao.getString(THEME_MODE, ThemeMode.ZENITH.name)
            _themeMode.value =
                try {
                    if (savedMode == "MATERIAL_YOU") ThemeMode.EXPRESSIVE else ThemeMode.valueOf(savedMode)
                } catch (_: Exception) {
                    ThemeMode.ZENITH
                }
            _isAmoledMode.value = settingsDao.getBoolean(AMOLED_MODE, false)
            val savedDarkConfig = settingsDao.getString(DARK_MODE_CONFIG, DarkModeConfig.SYSTEM.name)
            _darkModeConfig.value =
                try {
                    DarkModeConfig.valueOf(savedDarkConfig)
                } catch (_: Exception) {
                    DarkModeConfig.SYSTEM
                }
            _isOnboarded.value = settingsDao.getBoolean(IS_ONBOARDED, false)
            _isImmersiveModeEnabled.value = settingsDao.getBoolean(IS_IMMERSIVE_MODE, true)
            _appIcon.value = settingsDao.getString(APP_ICON, "primary")
            _isBlurEnabled.value = settingsDao.getBoolean(IS_BLUR_ENABLED, true)
            _isBlurPanelsEnabled.value = settingsDao.getBoolean(IS_BLUR_PANELS, true)
            _isBlurCardsEnabled.value = settingsDao.getBoolean(IS_BLUR_CARDS, true)
            _isBlurDetailsEnabled.value = settingsDao.getBoolean(IS_BLUR_DETAILS, true)
            _isDynamicIconColorEnabled.value = settingsDao.getBoolean(IS_DYNAMIC_ICON_COLOR, true)
        }

        override fun setThemeMode(mode: ThemeMode) {
            _themeMode.value = mode
            scope.launch(appDispatchers.io) {
                settingsDao.putString(THEME_MODE, mode.name)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setAmoledMode(enabled: Boolean) {
            _isAmoledMode.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(AMOLED_MODE, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setDarkModeConfig(config: DarkModeConfig) {
            _darkModeConfig.value = config
            scope.launch(appDispatchers.io) {
                settingsDao.putString(DARK_MODE_CONFIG, config.name)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setOnboarded(enabled: Boolean) {
            _isOnboarded.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_ONBOARDED, enabled)
            }
        }

        override fun setImmersiveModeEnabled(enabled: Boolean) {
            _isImmersiveModeEnabled.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_IMMERSIVE_MODE, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setAppIcon(iconName: String) {
            _appIcon.value = iconName
            scope.launch(appDispatchers.io) {
                settingsDao.putString(APP_ICON, iconName)
                updateLauncherIcon(iconName)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setBlurEnabled(enabled: Boolean) {
            _isBlurEnabled.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_BLUR_ENABLED, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setBlurPanelsEnabled(enabled: Boolean) {
            _isBlurPanelsEnabled.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_BLUR_PANELS, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setBlurCardsEnabled(enabled: Boolean) {
            _isBlurCardsEnabled.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_BLUR_CARDS, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setBlurDetailsEnabled(enabled: Boolean) {
            _isBlurDetailsEnabled.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_BLUR_DETAILS, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        override fun setDynamicIconColorEnabled(enabled: Boolean) {
            _isDynamicIconColorEnabled.value = enabled
            scope.launch(appDispatchers.io) {
                settingsDao.putBoolean(IS_DYNAMIC_ICON_COLOR, enabled)
                playerSettingsManagerLazy().triggerSync()
            }
        }

        private fun updateLauncherIcon(iconName: String) {
            launcherIconManager.updateLauncherIcon(iconName)
        }
    }
