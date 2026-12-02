package com.pilldev.zenith.ui.permission

import com.pilldev.zenith.di.AppScope
import me.tatarka.inject.annotations.Inject

@AppScope
public class JvmNotificationPermissionManager
    @Inject
    constructor() : DefaultNotificationPermissionManager()
