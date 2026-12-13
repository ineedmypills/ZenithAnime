package com.pilldev.zenith.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.layout.isMediumWidth
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import io.github.kmpbits.skeletal.SkeletonContainer
import io.github.kmpbits.skeletal.SkeletonShape

@Composable
public fun HomeScreenSkeleton(
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val horizontalMargin = widthSizeClass.horizontalMargin
    val heroHeight = heroBannerHeight(isCompactHeight = windowSizeClass.isCompactHeight, widthSizeClass = widthSizeClass)
    val cardWidth =
        when {
            widthSizeClass.isAtLeastExpandedWidth -> 180.dp
            widthSizeClass.isMediumWidth -> 160.dp
            else -> ZenithPosterDefaults.SmallCardWidth
        }
    val gridColumnCount =
        when {
            widthSizeClass.isAtLeastExpandedWidth -> 4
            widthSizeClass.isMediumWidth -> 3
            else -> 2
        }
    val isNavRail = rememberNavigationSuiteType() == NavigationSuiteType.NavigationRail
    val staticBgColor = MaterialTheme.colorScheme.surfaceContainerHigh

    SkeletonContainer(
        loading = !isLowPerf,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(
                        bottom = com.pilldev.zenith.ui.layout
                            .zenithBottomContentPadding()
                    ),
        ) {
            // Hero banner placeholder matching real HeroBanner height
            Card(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .skeleton(SkeletonShape.Auto),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = staticBgColor),
            ) {}

            Spacer(modifier = Modifier.height(24.dp))

            // Section title placeholder
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = horizontalMargin)
                        .width(160.dp)
                        .height(28.dp)
                        .clip(MaterialTheme.shapes.small)
                        .then(if (isLowPerf) Modifier.background(staticBgColor) else Modifier)
                        .skeleton(SkeletonShape.Auto),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Trending anime cards row placeholder
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalMargin),
                horizontalArrangement = Arrangement.spacedBy(if (widthSizeClass.isAtLeastExpandedWidth) 16.dp else 12.dp),
            ) {
                items(
                    count = 5,
                    key = { it },
                ) {
                    Column(modifier = Modifier.width(cardWidth)) {
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                                    .clip(MaterialTheme.shapes.large)
                                    .skeleton(SkeletonShape.Auto),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = staticBgColor),
                        ) {}
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(16.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .then(if (isLowPerf) Modifier.background(staticBgColor) else Modifier)
                                    .skeleton(SkeletonShape.Auto),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(12.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .then(if (isLowPerf) Modifier.background(staticBgColor) else Modifier)
                                    .skeleton(SkeletonShape.Auto),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section title for popular / recommendations
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = horizontalMargin)
                        .width(220.dp)
                        .height(28.dp)
                        .clip(MaterialTheme.shapes.small)
                        .then(if (isLowPerf) Modifier.background(staticBgColor) else Modifier)
                        .skeleton(SkeletonShape.Auto),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Popular anime cards placeholder row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalMargin),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(gridColumnCount) {
                    Column(modifier = Modifier.weight(1f)) {
                        Card(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                                    .clip(MaterialTheme.shapes.large)
                                    .skeleton(SkeletonShape.Auto),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = staticBgColor),
                        ) {}
                    }
                }
            }
        }
    }
}
