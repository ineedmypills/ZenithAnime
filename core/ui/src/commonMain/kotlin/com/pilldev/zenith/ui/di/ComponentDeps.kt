package com.pilldev.zenith.ui.di

import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.ui.system.SystemStatusManager
import me.tatarka.inject.annotations.Inject

/**
 * Common UI and infrastructure dependencies shared by Decompose components.
 */
class ComponentDeps
    @Inject
    constructor(
        /** Repository for accessing player and application settings. */
        val playerSettingsRepository: PlayerSettingsRepository,
        /** Manager for checking system and network status. */
        val systemStatusManager: SystemStatusManager,
        /** Application Coroutine dispatchers. */
        val appDispatchers: AppDispatchers,
    )
