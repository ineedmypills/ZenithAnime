package com.pilldev.zenith.feature.details.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.kmpbits.skeletal.SkeletalScope
import io.github.kmpbits.skeletal.SkeletonShape

@Composable
internal fun SkeletalScope.DetailsSkeletonLoading(
    modifier: Modifier = Modifier,
) {
    Spacer(modifier = Modifier.height(32.dp))
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.6f)
                    .height(20.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .skeleton(SkeletonShape.Auto),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.4f)
                    .height(16.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .skeleton(SkeletonShape.Auto),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .skeleton(SkeletonShape.Auto),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.9f)
                    .height(14.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .skeleton(SkeletonShape.Auto),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(0.75f)
                    .height(14.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .skeleton(SkeletonShape.Auto),
        )
    }
}
