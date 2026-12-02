package com.pilldev.zenith.ui.components

import androidx.compose.runtime.Composable
import com.pilldev.zenith.domain.model.AppPlatform
import com.pilldev.zenith.ui.LocalPlatformInfoProvider

@Composable
public expect fun rememberVulkanSupported(): Boolean

@Composable
public fun rememberIsMobile(): Boolean = LocalPlatformInfoProvider.current.platform != AppPlatform.Desktop
