package com.pilldev.zenith.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.theme.ZenithEmerald
import com.pilldev.zenith.ui.theme.ZenithNeon
import com.pilldev.zenith.ui.theme.ZenithSurface

/**
 * 4 Canonical Zenith Brand Icon Variants.
 */
public enum class AppIconVariant(
    public val id: String
) {
    PRIMARY("primary"),
    PRIMARY_INVERTED("primary_inverted"),
    SECONDARY("secondary"),
    SECONDARY_INVERTED("secondary_inverted");

    public companion object {
        public fun fromId(id: String): AppIconVariant = entries.firstOrNull { it.id == id } ?: PRIMARY
    }
}

/**
 * Official Zenith Lightning Bolt Path renderer matching Android `ic_launcher_fg_primary.xml`.
 */
public fun DrawScope.drawZenithBolt(color: Color) {
    val scaleX = size.width / 24f
    val scaleY = size.height / 24f
    val path =
        Path().apply {
            moveTo(13f * scaleX, 2f * scaleY)
            lineTo(3f * scaleX, 14f * scaleY)
            lineTo(12f * scaleX, 14f * scaleY)
            lineTo(11f * scaleX, 22f * scaleY)
            lineTo(21f * scaleX, 10f * scaleY)
            lineTo(12f * scaleX, 10f * scaleY)
            close()
        }
    drawPath(path = path, color = color)
    drawPath(
        path = path,
        color = color,
        style =
            Stroke(
                width = 2f * scaleX,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
    )
}

/**
 * Gradient overload for official Zenith Lightning Bolt.
 */
public fun DrawScope.drawZenithBolt(brush: Brush) {
    val scaleX = size.width / 24f
    val scaleY = size.height / 24f
    val path =
        Path().apply {
            moveTo(13f * scaleX, 2f * scaleY)
            lineTo(3f * scaleX, 14f * scaleY)
            lineTo(12f * scaleX, 14f * scaleY)
            lineTo(11f * scaleX, 22f * scaleY)
            lineTo(21f * scaleX, 10f * scaleY)
            lineTo(12f * scaleX, 10f * scaleY)
            close()
        }
    drawPath(path = path, brush = brush)
    drawPath(
        path = path,
        brush = brush,
        style =
            Stroke(
                width = 2f * scaleX,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
    )
}

/**
 * Standalone painter for Zenith window icon and icon previews matching Android `ic_launcher_fg_primary.xml`.
 */
public class ZenithIconPainter(
    public val variant: AppIconVariant = AppIconVariant.PRIMARY,
    public val cornerRadiusRatio: Float = 0.20f,
) : Painter() {
    private var customBgColor: Color? = null
    private var customBoltColor: Color? = null

    public constructor(
        bgColor: Color,
        boltColor: Color,
        cornerRadiusRatio: Float = 0.20f,
    ) : this(AppIconVariant.PRIMARY, cornerRadiusRatio) {
        this.customBgColor = bgColor
        this.customBoltColor = boltColor
    }

    override val intrinsicSize: Size = Size(128f, 128f)

    override fun DrawScope.onDraw() {
        val cornerRadius = CornerRadius(size.width * cornerRadiusRatio)

        val bgColor = customBgColor
        if (bgColor != null) {
            drawRoundRect(
                color = bgColor,
                size = size,
                cornerRadius = cornerRadius,
            )
        } else {
            when (variant) {
                AppIconVariant.PRIMARY -> {
                    drawRoundRect(
                        color = ZenithNeon,
                        size = size,
                        cornerRadius = cornerRadius,
                    )
                }
                AppIconVariant.PRIMARY_INVERTED, AppIconVariant.SECONDARY_INVERTED -> {
                    drawRoundRect(
                        color = ZenithSurface,
                        size = size,
                        cornerRadius = cornerRadius,
                    )
                }
                AppIconVariant.SECONDARY -> {
                    drawRoundRect(
                        brush =
                            Brush.linearGradient(
                                colors = listOf(ZenithNeon, ZenithEmerald),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            ),
                        size = size,
                        cornerRadius = cornerRadius,
                    )
                }
            }
        }

        val boltWidth = size.width * 0.60f
        val boltHeight = size.height * 0.60f
        val offsetX = (size.width - boltWidth) / 2f
        val offsetY = (size.height - boltHeight) / 2f
        val scaleX = boltWidth / 24f
        val scaleY = boltHeight / 24f
        val strokeWidth = 2f * scaleX

        val path =
            Path().apply {
                moveTo(offsetX + 13f * scaleX, offsetY + 2f * scaleY)
                lineTo(offsetX + 3f * scaleX, offsetY + 14f * scaleY)
                lineTo(offsetX + 12f * scaleX, offsetY + 14f * scaleY)
                lineTo(offsetX + 11f * scaleX, offsetY + 22f * scaleY)
                lineTo(offsetX + 21f * scaleX, offsetY + 10f * scaleY)
                lineTo(offsetX + 12f * scaleX, offsetY + 10f * scaleY)
                close()
            }

        val strokeStyle =
            Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )

        val boltColor = customBoltColor
        if (boltColor != null) {
            drawPath(path = path, color = boltColor)
            drawPath(path = path, color = boltColor, style = strokeStyle)
        } else {
            when (variant) {
                AppIconVariant.PRIMARY, AppIconVariant.SECONDARY -> {
                    drawPath(path = path, color = Color.Black)
                    drawPath(path = path, color = Color.Black, style = strokeStyle)
                }
                AppIconVariant.PRIMARY_INVERTED -> {
                    drawPath(path = path, color = ZenithNeon)
                    drawPath(path = path, color = ZenithNeon, style = strokeStyle)
                }
                AppIconVariant.SECONDARY_INVERTED -> {
                    val brush =
                        Brush.linearGradient(
                            colors = listOf(ZenithNeon, ZenithEmerald),
                            start = Offset(offsetX + 3f * scaleX, offsetY + 2f * scaleY),
                            end = Offset(offsetX + 21f * scaleX, offsetY + 22f * scaleY),
                        )
                    drawPath(path = path, brush = brush)
                    drawPath(path = path, brush = brush, style = strokeStyle)
                }
            }
        }
    }
}

/**
 * Official Zenith Application Logo component with official brand colors & canonical geometry.
 */
@Composable
public fun ZenithAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    variant: AppIconVariant = AppIconVariant.PRIMARY,
    cornerRadiusRatio: Float = 0.20f,
) {
    val painter =
        remember(variant, cornerRadiusRatio) {
            ZenithIconPainter(variant = variant, cornerRadiusRatio = cornerRadiusRatio)
        }
    Image(
        painter = painter,
        contentDescription = null,
        modifier = modifier.size(size),
    )
}

/**
 * Overload for custom color pairing.
 */
@Composable
public fun ZenithAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    containerColor: Color = ZenithNeon,
    iconColor: Color = Color.Black,
    cornerRadiusRatio: Float = 0.20f,
) {
    val painter =
        remember(containerColor, iconColor, cornerRadiusRatio) {
            ZenithIconPainter(
                bgColor = containerColor,
                boltColor = iconColor,
                cornerRadiusRatio = cornerRadiusRatio,
            )
        }
    Image(
        painter = painter,
        contentDescription = null,
        modifier = modifier.size(size),
    )
}
