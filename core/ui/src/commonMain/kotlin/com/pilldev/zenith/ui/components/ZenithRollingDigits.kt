package com.pilldev.zenith.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import com.pilldev.zenith.ui.format.formatPlayerTime
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithMotion

/**
 * A per-character animated rolling number composable where static delimiters
 * (':', '/', ' ', '+', '-', 's', '×', etc.) remain fixed in place while each individual
 * numeric character smoothly slides vertically ONLY when its specific digit value changes.
 */
@Composable
public fun ZenithRollingDigits(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
) {
    val motion = MaterialTheme.zenithMotion
    val reduceMotion = LocalIsLowPerf.current || motion.isReducedMotion
    val slideSpec = if (reduceMotion) snap() else motion.fastSpatial<IntOffset>()
    val fadeSpec = if (reduceMotion) snap() else motion.fastEffects<Float>()

    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = text
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        text.forEachIndexed { index, char ->
            if (char.isDigit()) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
                        } else {
                            val isIncreasing = targetState >= initialState
                            val slideInOffset: (Int) -> Int = if (isIncreasing) {
                                { it / 2 }
                            } else {
                                { -it / 2 }
                            }
                            val slideOutOffset: (Int) -> Int = if (isIncreasing) {
                                { -it / 2 }
                            } else {
                                { it / 2 }
                            }

                            (
                                slideInVertically(slideSpec, slideInOffset) +
                                    fadeIn(fadeSpec)
                            ).togetherWith(
                                slideOutVertically(slideSpec, slideOutOffset) +
                                    fadeOut(fadeSpec),
                            ).using(SizeTransform(clip = false))
                        }
                    },
                    label = "rolling_digit_$index",
                ) { digitChar ->
                    Text(
                        text = digitChar.toString(),
                        style = style,
                        color = color,
                        fontWeight = fontWeight,
                        softWrap = false,
                        maxLines = 1,
                    )
                }
            } else {
                Text(
                    text = char.toString(),
                    style = style,
                    color = color,
                    fontWeight = fontWeight,
                    softWrap = false,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Animated rolling timecode text formatted as "mm:ss / mm:ss" or "hh:mm:ss / hh:mm:ss".
 * Delimiters remain fixed in place while individual numeric digits roll vertically.
 */
@Composable
public fun ZenithRollingTimeText(
    currentPositionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    delimiter: String = " / ",
) {
    val formattedCurrent = formatPlayerTime(currentPositionMs)
    val formattedDuration = formatPlayerTime(durationMs)
    val fullTimeText = "$formattedCurrent$delimiter$formattedDuration"

    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = fullTimeText
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZenithRollingDigits(
            text = formattedCurrent,
            style = style,
            color = color,
        )
        Text(
            text = delimiter,
            style = style,
            color = color,
            softWrap = false,
            maxLines = 1,
        )
        ZenithRollingDigits(
            text = formattedDuration,
            style = style,
            color = color,
        )
    }
}
