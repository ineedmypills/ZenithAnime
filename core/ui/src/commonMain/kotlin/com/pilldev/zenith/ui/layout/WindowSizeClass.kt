package com.pilldev.zenith.ui.layout

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * Full 5-breakpoint Material 3 Expressive width classification:
 * - [Compact]: `< 600.dp` (16.dp horizontal margin)
 * - [Medium]: `600..839.dp` (24.dp horizontal margin)
 * - [Expanded]: `840..1199.dp` (24.dp horizontal margin)
 * - [Large]: `1200..1599.dp` (24.dp horizontal margin)
 * - [ExtraLarge]: `>= 1600.dp` (24.dp horizontal margin)
 */
public enum class ZenithWidthSizeClass {
    Compact,
    Medium,
    Expanded,
    Large,
    ExtraLarge,
    ;

    public companion object {
        public fun fromWidth(width: Dp): ZenithWidthSizeClass =
            when {
                width < 600.dp -> Compact
                width < 840.dp -> Medium
                width < 1200.dp -> Expanded
                width < 1600.dp -> Large
                else -> ExtraLarge
            }
    }
}

public val LocalZenithWidthSizeClass: ProvidableCompositionLocal<ZenithWidthSizeClass> =
    compositionLocalOf { ZenithWidthSizeClass.Compact }

public val ZenithWidthSizeClass.horizontalMargin: Dp
    get() = if (this == ZenithWidthSizeClass.Compact) 16.dp else 24.dp

public val WindowSizeClass.horizontalMargin: Dp
    get() = if (isCompactWidth) 16.dp else 24.dp

public val ZenithWidthSizeClass.isCompactWidth: Boolean
    get() = this == ZenithWidthSizeClass.Compact

public val ZenithWidthSizeClass.isMediumWidth: Boolean
    get() = this == ZenithWidthSizeClass.Medium

public val ZenithWidthSizeClass.isExpandedWidth: Boolean
    get() = this == ZenithWidthSizeClass.Expanded

public val ZenithWidthSizeClass.isLargeWidth: Boolean
    get() = this == ZenithWidthSizeClass.Large

public val ZenithWidthSizeClass.isExtraLargeWidth: Boolean
    get() = this == ZenithWidthSizeClass.ExtraLarge

public val ZenithWidthSizeClass.isAtLeastMediumWidth: Boolean
    get() = this != ZenithWidthSizeClass.Compact

public val ZenithWidthSizeClass.isAtLeastExpandedWidth: Boolean
    get() = ordinal >= ZenithWidthSizeClass.Expanded.ordinal

public val ZenithWidthSizeClass.isAtLeastLargeWidth: Boolean
    get() = ordinal >= ZenithWidthSizeClass.Large.ordinal

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
private val DefaultWindowSizeClass = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp))

public val LocalWindowSizeClass: ProvidableCompositionLocal<WindowSizeClass> =
    compositionLocalOf { DefaultWindowSizeClass }

public val WindowSizeClass.isCompactWidth: Boolean
    get() = widthSizeClass == WindowWidthSizeClass.Compact

public val WindowSizeClass.isMediumWidth: Boolean
    get() = widthSizeClass == WindowWidthSizeClass.Medium

public val WindowSizeClass.isExpandedWidth: Boolean
    get() = widthSizeClass == WindowWidthSizeClass.Expanded

public val WindowSizeClass.isAtLeastMediumWidth: Boolean
    get() = widthSizeClass != WindowWidthSizeClass.Compact

public val WindowSizeClass.isCompactHeight: Boolean
    get() = heightSizeClass == androidx.compose.material3.windowsizeclass.WindowHeightSizeClass.Compact

public enum class NavigationSuiteType {
    NavigationBar,
    NavigationRail,
}

public val LocalNavigationSuiteType: ProvidableCompositionLocal<NavigationSuiteType> =
    compositionLocalOf { NavigationSuiteType.NavigationBar }

public val LocalBottomBarHeight: ProvidableCompositionLocal<Dp> =
    compositionLocalOf { Dp.Unspecified }

@Composable
public fun rememberNavigationSuiteType(): NavigationSuiteType = LocalNavigationSuiteType.current

/**
 * Computes the real bottom content clearance above the floating bottom navigation bar
 * (or [extra] alone when using a navigation rail or when the bottom bar is hidden).
 */
@Composable
public fun zenithBottomContentPadding(extra: Dp = 24.dp): Dp {
    val isNavRail = LocalNavigationSuiteType.current == NavigationSuiteType.NavigationRail
    if (isNavRail) return extra
    val measured = LocalBottomBarHeight.current
    return if (measured == Dp.Unspecified) 80.dp + extra else measured + extra
}

@Composable
public fun rememberIsExpandedScreen(): Boolean = LocalWindowSizeClass.current.isExpandedWidth

@Composable
public expect fun calculateWindowSize(): WindowSizeClass

@Composable
public expect fun calculateZenithWidthSizeClass(): ZenithWidthSizeClass
