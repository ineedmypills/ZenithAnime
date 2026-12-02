package com.pilldev.zenith.ui.haptic

import com.pilldev.zenith.di.AppScope
import me.tatarka.inject.annotations.Inject

@AppScope
public class JvmHapticFeedbackManager
    @Inject
    constructor() : NoOpHapticFeedbackManager()
