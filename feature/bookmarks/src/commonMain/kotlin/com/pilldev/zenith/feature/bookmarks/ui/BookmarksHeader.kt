package com.pilldev.zenith.feature.bookmarks.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.zenithMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.material3.Material3
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.bookmarks_title

internal fun computeBookmarkTabCounts(bookmarks: List<BookmarkItem>): Map<String, Int> {
    if (bookmarks.isEmpty()) return mapOf("all" to 0)
    val counts = LinkedHashMap<String, Int>(8)
    counts["all"] = bookmarks.size
    for (item in bookmarks) {
        counts[item.status] = (counts[item.status] ?: 0) + 1
    }
    return counts
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun BookmarksHeader(
    categories: List<Pair<String, String>>,
    selectedTabIndex: Int,
    bookmarks: List<BookmarkItem>,
    onTabSelect: (Int) -> Unit,
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
    isBlurEnabled: Boolean = LocalBlurSettings.current.panels,
    hazeState: HazeState? = LocalHazeState.current,
) {
    val barSurfaceColor = MaterialTheme.colorScheme.surface
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isHazeApplied = isBlurEnabled && !isLowPerf && hazeState != null
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val motion = MaterialTheme.zenithMotion
    val horizontalMargin by animateDpAsState(
        targetValue = widthSizeClass.horizontalMargin,
        animationSpec = motion.defaultSpatial(),
        label = "bookmarks_header_h_margin",
    )
    val statusCounts = remember(bookmarks) { computeBookmarkTabCounts(bookmarks) }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (isHazeApplied) {
                        Modifier.hazeBlur(
                            input = HazeInput.Backdrop(hazeState),
                            style = HazeBlurStyle.Material3(containerColor = barSurfaceColor),
                        )
                    } else {
                        Modifier.background(barSurfaceColor)
                    },
                ),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompactHeight = LocalWindowSizeClass.current.isCompactHeight
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = statusBarHeight),
        ) {
            if (!isCompactHeight) {
                Text(
                    text = stringResource(Res.string.bookmarks_title),
                    style = LocalEmphasizedTypography.current.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .padding(horizontal = horizontalMargin)
                            .padding(top = 12.dp, bottom = 6.dp),
                )
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                edgePadding = horizontalMargin,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                categories.forEachIndexed { index, (code, name) ->
                    val isSelected = selectedTabIndex == index
                    val count = statusCounts[code] ?: 0
                    val badgeContainerColor by animateColorAsState(
                        targetValue =
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        animationSpec = motion.fastEffects(),
                        label = "BookmarkTabBadgeContainerColor",
                    )
                    val badgeContentColor by animateColorAsState(
                        targetValue =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        animationSpec = motion.fastEffects(),
                        label = "BookmarkTabBadgeContentColor",
                    )
                    val tabInteraction = remember(code) { MutableInteractionSource() }

                    Tab(
                        selected = isSelected,
                        onClick = { onTabSelect(index) },
                        interactionSource = tabInteraction,
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = MaterialTheme.shapes.small,
                                    interactionSource = tabInteraction,
                                    focusable = false,
                                ),
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = name,
                                    style = if (isSelected) {
                                        LocalEmphasizedTypography.current.titleSmall
                                    } else {
                                        MaterialTheme.typography.titleSmall
                                    },
                                )
                                if (count > 0) {
                                    Surface(
                                        color = badgeContainerColor,
                                        shape = CircleShape,
                                    ) {
                                        AnimatedContent(
                                            targetState = count,
                                            transitionSpec = {
                                                (
                                                    slideInVertically(motion.defaultSpatial()) { it / 2 } +
                                                        fadeIn(motion.fastEffects())
                                                ).togetherWith(
                                                    slideOutVertically(motion.defaultSpatial()) { -it / 2 } +
                                                        fadeOut(motion.fastEffects()),
                                                ).using(SizeTransform(clip = false))
                                            },
                                            label = "BookmarkCountTransition",
                                        ) { targetCount ->
                                            Text(
                                                text = targetCount.toString(),
                                                style = LocalEmphasizedTypography.current.labelSmall,
                                                color = badgeContentColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
