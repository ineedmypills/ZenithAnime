package com.pilldev.zenith.feature.search.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.zenithShapes
import io.github.kmpbits.skeletal.SkeletonContainer
import io.github.kmpbits.skeletal.SkeletonShape

@Composable
internal fun SearchSkeletonLoading(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    minColumnSize: Dp = 340.dp,
    isLowPerf: Boolean = LocalIsLowPerf.current,
) {
    val staticBgColor = MaterialTheme.colorScheme.surfaceContainerHigh

    SkeletonContainer(
        loading = !isLowPerf,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = minColumnSize),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(count = 6, key = { it }) {
                OutlinedCard(
                    shape = MaterialTheme.zenithShapes.largeIncreased,
                    colors =
                        CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(
                                        width = ZenithPosterDefaults.SearchThumbnailWidth,
                                        height = ZenithPosterDefaults.SearchThumbnailHeight,
                                    ).clip(MaterialTheme.shapes.small)
                                    .then(
                                        if (isLowPerf) {
                                            Modifier.background(staticBgColor)
                                        } else {
                                            Modifier.skeleton(SkeletonShape.Auto)
                                        },
                                    ),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(0.82f)
                                        .height(20.dp)
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .then(
                                            if (isLowPerf) {
                                                Modifier.background(staticBgColor)
                                            } else {
                                                Modifier.skeleton(SkeletonShape.Auto)
                                            },
                                        ),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(14.dp)
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .then(
                                            if (isLowPerf) {
                                                Modifier.background(staticBgColor)
                                            } else {
                                                Modifier.skeleton(SkeletonShape.Auto)
                                            },
                                        ),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(0.32f)
                                        .height(24.dp)
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .then(
                                            if (isLowPerf) {
                                                Modifier.background(staticBgColor)
                                            } else {
                                                Modifier.skeleton(SkeletonShape.Auto)
                                            },
                                        ),
                            )
                        }
                    }
                }
            }
        }
    }
}
