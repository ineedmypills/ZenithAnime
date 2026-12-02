package com.pilldev.zenith.ui.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.pilldev.zenith.di.AppScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import me.tatarka.inject.annotations.Inject

@AppScope
open class SystemStatusManager(
    private val powerManagerProvider: () -> Boolean,
    public open val isDebug: Boolean = false,
) {
    @Inject
    constructor() : this({ false }, false)

    private val _isPowerSaveMode = MutableStateFlow(powerManagerProvider())
    open val isPowerSaveMode: StateFlow<Boolean> = _isPowerSaveMode.asStateFlow()

    open fun updatePowerSaveMode() {
        _isPowerSaveMode.value = powerManagerProvider()
    }
}

@Composable
fun rememberIsLowPerformanceMode(systemStatusManager: SystemStatusManager): Boolean {
    val isPowerSaveMode by systemStatusManager.isPowerSaveMode.collectAsState()
    return isPowerSaveMode
}
