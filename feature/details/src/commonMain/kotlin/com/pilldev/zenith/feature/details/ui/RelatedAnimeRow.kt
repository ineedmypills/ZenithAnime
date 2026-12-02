package com.pilldev.zenith.feature.details.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.feature.details.ui.components.RelatedAnimeCard
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.related_titles

@Composable
internal fun RelatedAnimeRow(
    relatedAnimeList: List<RelatedAnime>,
    relatedPosters: Map<Int, String>,
    onAnimeTagClick: (Int) -> Unit,
    detailPrimary: Color,
    isLowPerf: Boolean,
    onRelatedAnimeClick: ((Anime, String?) -> Unit)? = null,
) {
    if (relatedAnimeList.isEmpty()) return

    Column {
        Spacer(modifier = Modifier.height(56.dp))
        Text(
            text = stringResource(Res.string.related_titles),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(24.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            itemsIndexed(
                items = relatedAnimeList,
                key = { index, it -> it.anime?.id ?: "related_${index}_${it.relation}" },
                contentType = { _, _ -> "related_anime_card" },
            ) { index, related ->
                related.anime?.let { relatedAnime ->
                    val poster = relatedPosters[relatedAnime.id]
                    RelatedAnimeCard(
                        anime = relatedAnime,
                        posterUrl = poster,
                        relation = related.relation,
                        onClick = {
                            if (onRelatedAnimeClick != null) {
                                onRelatedAnimeClick(relatedAnime, poster)
                            } else {
                                onAnimeTagClick(relatedAnime.id)
                            }
                        },
                        primaryColor = detailPrimary,
                        isLowPerf = isLowPerf,
                    )
                }
            }
        }
    }
}
