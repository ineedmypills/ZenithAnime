package com.pilldev.zenith.ui.theme

import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// 10-step Material 3 Expressive corner scale (0/4/8/12/16/20/28/32/48/full)
public val CornerNone: RoundedCornerShape = RoundedCornerShape(0.dp)
public val CornerExtraSmall: RoundedCornerShape = RoundedCornerShape(4.dp)
public val CornerSmall: RoundedCornerShape = RoundedCornerShape(8.dp)
public val CornerMedium: RoundedCornerShape = RoundedCornerShape(12.dp)
public val CornerLarge: RoundedCornerShape = RoundedCornerShape(16.dp)
public val CornerLargeIncreased: RoundedCornerShape = RoundedCornerShape(20.dp)
public val CornerExtraLarge: RoundedCornerShape = RoundedCornerShape(28.dp)
public val CornerExtraLargeIncreased: RoundedCornerShape = RoundedCornerShape(32.dp)
public val CornerExtraExtraLarge: RoundedCornerShape = RoundedCornerShape(48.dp)
public val CornerFull: Shape = CircleShape
public val SegmentedListGap: Dp = 2.dp

/**
 * Computes the M3 Expressive segmented list item corner shape (`16.dp` outer ends, `4.dp` inner corners),
 * morphing to full `16.dp` when [selected] or single-item.
 */
public fun segmentedItemShape(
    index: Int,
    count: Int,
    selected: Boolean = false,
): RoundedCornerShape =
    when {
        selected || count <= 1 -> CornerLarge
        index == 0 ->
            RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = 4.dp,
                bottomEnd = 4.dp,
            )
        index == count - 1 ->
            RoundedCornerShape(
                topStart = 4.dp,
                topEnd = 4.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp,
            )
        else -> CornerExtraSmall
    }

/**
 * M3 Expressive animated shape morph for segmented list items.
 * Synchronizes top and bottom corner radii inside a single [updateTransition] using the
 * spatial spring token (`fastSpatial`), snapping cleanly when reduced motion is active.
 */
@Composable
public fun animateSegmentedItemShape(
    index: Int,
    count: Int,
    selected: Boolean,
): RoundedCornerShape {
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val spec = if (reduceMotion) snap() else motion.fastSpatial<Dp>()
    val transition = updateTransition(targetState = selected, label = "segmentedItemShape_$index")

    val topRadius by transition.animateDp(
        transitionSpec = { spec },
        label = "segmentedTopRadius",
    ) { isSelected ->
        if (isSelected || count <= 1 || index == 0) 16.dp else 4.dp
    }
    val bottomRadius by transition.animateDp(
        transitionSpec = { spec },
        label = "segmentedBottomRadius",
    ) { isSelected ->
        if (isSelected || count <= 1 || index == count - 1) 16.dp else 4.dp
    }

    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )
}

/**
 * Subtle M3 Expressive tactile press scale applied strictly in the graphics layer
 * (no layout invalidation during animation frames), respecting reduced-motion settings.
 */
public fun Modifier.zenithExpressivePress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier =
    composed {
        val isPressed by interactionSource.collectIsPressedAsState()
        val motion = MaterialTheme.zenithMotion
        val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
        val scaleState =
            animateFloatAsState(
                targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
                animationSpec = if (reduceMotion) snap() else motion.fastSpatial(),
                label = "zenithExpressivePressScale",
            )
        graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
    }

// Common asymmetric shapes composed via ZeroCornerSize
public val CornerExtraLargeTop: RoundedCornerShape =
    CornerExtraLarge.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
public val CornerExtraLargeStart: RoundedCornerShape =
    CornerExtraLarge.copy(topEnd = ZeroCornerSize, bottomEnd = ZeroCornerSize)
public val CornerExtraLargeEnd: RoundedCornerShape =
    CornerExtraLarge.copy(topStart = ZeroCornerSize, bottomStart = ZeroCornerSize)
public val CornerLargeTop: RoundedCornerShape =
    CornerLarge.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
public val CornerLargeStart: RoundedCornerShape =
    CornerLarge.copy(topEnd = ZeroCornerSize, bottomEnd = ZeroCornerSize)
public val CornerLargeEnd: RoundedCornerShape =
    CornerLarge.copy(topStart = ZeroCornerSize, bottomStart = ZeroCornerSize)
public val CornerMediumTop: RoundedCornerShape =
    CornerMedium.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)
public val CornerExtraSmallTop: RoundedCornerShape =
    CornerExtraSmall.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)

/**
 * Computes an optically balanced nested corner radius (`inner = outer - padding`).
 */
public fun nestedCornerRadius(
    outerRadius: Dp,
    padding: Dp,
): Dp = (outerRadius - padding).coerceAtLeast(0.dp)

/**
 * Creates a rounded rectangle shape for a nested element using `inner = outer - padding`.
 */
public fun nestedCornerShape(
    outerRadius: Dp,
    padding: Dp,
): RoundedCornerShape = RoundedCornerShape(nestedCornerRadius(outerRadius, padding))

/**
 * Complete 10-step Material 3 Expressive shape scale exposed alongside [MaterialTheme.shapes],
 * since `compose-material3:1.9.0` keeps `largeIncreased`, `extraLargeIncreased`, and
 * `extraExtraLarge` internal on [Shapes].
 */
@Immutable
public class ZenithShapes(
    public val none: RoundedCornerShape = CornerNone,
    public val extraSmall: RoundedCornerShape = CornerExtraSmall,
    public val small: RoundedCornerShape = CornerSmall,
    public val medium: RoundedCornerShape = CornerMedium,
    public val large: RoundedCornerShape = CornerLarge,
    public val largeIncreased: RoundedCornerShape = CornerLargeIncreased,
    public val extraLarge: RoundedCornerShape = CornerExtraLarge,
    public val extraLargeIncreased: RoundedCornerShape = CornerExtraLargeIncreased,
    public val extraExtraLarge: RoundedCornerShape = CornerExtraExtraLarge,
    public val full: Shape = CornerFull,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ZenithShapes) return false
        return none == other.none &&
            extraSmall == other.extraSmall &&
            small == other.small &&
            medium == other.medium &&
            large == other.large &&
            largeIncreased == other.largeIncreased &&
            extraLarge == other.extraLarge &&
            extraLargeIncreased == other.extraLargeIncreased &&
            extraExtraLarge == other.extraExtraLarge &&
            full == other.full
    }

    override fun hashCode(): Int {
        var result = none.hashCode()
        result = 31 * result + extraSmall.hashCode()
        result = 31 * result + small.hashCode()
        result = 31 * result + medium.hashCode()
        result = 31 * result + large.hashCode()
        result = 31 * result + largeIncreased.hashCode()
        result = 31 * result + extraLarge.hashCode()
        result = 31 * result + extraLargeIncreased.hashCode()
        result = 31 * result + extraExtraLarge.hashCode()
        result = 31 * result + full.hashCode()
        return result
    }
}

public val DefaultZenithShapes: ZenithShapes = ZenithShapes()

public val LocalZenithShapes: ProvidableCompositionLocal<ZenithShapes> =
    staticCompositionLocalOf { DefaultZenithShapes }

public val MaterialTheme.zenithShapes: ZenithShapes
    @Composable
    @ReadOnlyComposable
    get() = LocalZenithShapes.current

public val ExpressiveShapes: Shapes =
    Shapes(
        extraSmall = CornerExtraSmall,
        small = CornerSmall,
        medium = CornerMedium,
        large = CornerLarge,
        extraLarge = CornerExtraLarge,
    )
