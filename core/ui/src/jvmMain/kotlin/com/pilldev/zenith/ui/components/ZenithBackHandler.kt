package com.pilldev.zenith.ui.components

import androidx.compose.runtime.Composable

@Composable
public actual fun ZenithBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // Desktop JVM does not have system touch back events
}
