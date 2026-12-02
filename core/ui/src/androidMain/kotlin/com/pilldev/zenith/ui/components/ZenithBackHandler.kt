package com.pilldev.zenith.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
public actual fun ZenithBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}
