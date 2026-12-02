package com.pilldev.zenith.ui.layout

import android.app.Activity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
public actual fun calculateWindowSize(): WindowSizeClass {
    val context = LocalContext.current
    return if (context is Activity) {
        calculateWindowSizeClass(context)
    } else {
        val configuration = LocalConfiguration.current
        WindowSizeClass.calculateFromSize(DpSize(configuration.screenWidthDp.dp, configuration.screenHeightDp.dp))
    }
}

@Composable
public actual fun calculateZenithWidthSizeClass(): ZenithWidthSizeClass {
    val configuration = LocalConfiguration.current
    return ZenithWidthSizeClass.fromWidth(configuration.screenWidthDp.dp)
}
