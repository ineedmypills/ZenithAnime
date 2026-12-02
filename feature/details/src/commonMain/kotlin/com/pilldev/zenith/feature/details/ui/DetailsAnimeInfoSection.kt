package com.pilldev.zenith.feature.details.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.ui.components.CatalogTag
import com.pilldev.zenith.ui.components.CatalogText
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.genres_label
import zenith.core.ui.generated.resources.no_description
import zenith.core.ui.generated.resources.studios_label

@Composable
public fun DetailsAnimeInfoSection(
    detail: Anime,
    state: DetailsStore.State,
    detailPrimary: Color,
    isLowPerf: Boolean,
    onAnimeTagClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onCharacterClick: (Int) -> Unit = {},
    onPersonClick: (Int) -> Unit = {},
    onMangaClick: (Int) -> Unit = {},
    onExternalUrlClick: (String) -> Unit = {},
    onRelatedAnimeClick: ((Anime, String?) -> Unit)? = null,
) {
    Column(modifier = modifier) {
        val hasGenres = !detail.genres.isNullOrEmpty()
        val hasStudios = !detail.studios.isNullOrEmpty()
        if (hasGenres || hasStudios) {
            Spacer(modifier = Modifier.height(16.dp))
            Column {
                if (hasGenres) {
                    val genresStr = detail.genres?.joinToString { g -> g.russian ?: g.name } ?: ""
                    Text(
                        text = stringResource(Res.string.genres_label, genresStr),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hasGenres && hasStudios) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (hasStudios) {
                    val studiosStr = detail.studios?.joinToString { s -> s.name } ?: ""
                    Text(
                        text = stringResource(Res.string.studios_label, studiosStr),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }

        val noDesc = stringResource(Res.string.no_description)
        val desc = detail.description?.takeIf { it.isNotBlank() } ?: noDesc
        CatalogText(
            text = desc,
            modifier = Modifier.fillMaxWidth(),
            linkColor = detailPrimary,
            onTagAction = { tag ->
                when (tag) {
                    is CatalogTag.Anime -> onAnimeTagClick(tag.id)
                    is CatalogTag.Character -> onCharacterClick(tag.id)
                    is CatalogTag.Person -> onPersonClick(tag.id)
                    is CatalogTag.Manga -> onMangaClick(tag.id)
                    is CatalogTag.Ranobe -> onMangaClick(tag.id)
                    is CatalogTag.ExternalUrl -> onExternalUrlClick(tag.url)
                }
            },
        )

        RelatedAnimeRow(
            relatedAnimeList = state.relatedAnime,
            relatedPosters = state.relatedPosters,
            onAnimeTagClick = onAnimeTagClick,
            detailPrimary = detailPrimary,
            isLowPerf = isLowPerf,
            onRelatedAnimeClick = onRelatedAnimeClick,
        )
    }
}
