package com.pilldev.zenith.feature.player.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
internal actual fun rememberIsTabletopPosture(): Boolean {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return false
    val layoutInfo by produceState<WindowLayoutInfo?>(initialValue = null, key1 = activity) {
        WindowInfoTracker
            .getOrCreate(activity)
            .windowLayoutInfo(activity)
            .collect { value = it }
    }
    return layoutInfo
        ?.displayFeatures
        ?.filterIsInstance<FoldingFeature>()
        ?.any { feature ->
            feature.state == FoldingFeature.State.HALF_OPENED &&
                feature.orientation == FoldingFeature.Orientation.HORIZONTAL
        } == true
}
