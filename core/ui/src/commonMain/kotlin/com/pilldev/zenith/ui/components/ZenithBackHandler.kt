package com.pilldev.zenith.ui.components

import androidx.compose.runtime.Composable

/**
 * Universal platform-aware BackHandler for Zenith.App.
 * On Android, intercepts system back gestures/buttons with full priority.
 * On Desktop JVM, handles Esc or navigation key events where applicable.
 */
@Composable
public expect fun ZenithBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)
