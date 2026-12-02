package com.pilldev.zenith.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

@OptIn(ExperimentalSharedTransitionApi::class)
public val LocalSharedTransitionScope: ProvidableCompositionLocal<SharedTransitionScope?> =
    compositionLocalOf<SharedTransitionScope?> {
        null
    }

public val LocalNavAnimatedVisibilityScope: ProvidableCompositionLocal<AnimatedVisibilityScope?> =
    compositionLocalOf<AnimatedVisibilityScope?> {
        null
    }

public val LocalNavAnimatedContentScope: ProvidableCompositionLocal<AnimatedVisibilityScope?> =
    LocalNavAnimatedVisibilityScope

/**
 * CompositionLocal containing the ID of the anime currently performing a shared transition.
 */
val LocalTransitioningAnimeId: androidx.compose.runtime.ProvidableCompositionLocal<Int?> =
    compositionLocalOf<Int?> {
        null
    }
