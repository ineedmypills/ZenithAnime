package com.pilldev.zenith.feature.details.ui.character

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.CharacterAnimeRole
import com.pilldev.zenith.domain.model.CharacterSeiyuu
import com.pilldev.zenith.domain.model.MangaId
import com.pilldev.zenith.domain.model.PersonId
import com.pilldev.zenith.feature.details.component.CharacterComponent
import com.pilldev.zenith.ui.components.CatalogTag
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.nestedCornerShape
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.entity_character_role
import zenith.core.ui.generated.resources.no_cover

@Composable
internal fun SeiyuuCard(
    seiyuu: CharacterSeiyuu,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.large
    val innerShape = nestedCornerShape(outerRadius = 16.dp, padding = 10.dp)
    val cardInteraction = remember { MutableInteractionSource() }

    OutlinedCard(
        onClick = onClick,
        interactionSource = cardInteraction,
        modifier =
            modifier
                .width(130.dp)
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = cardShape,
                    interactionSource = cardInteraction,
                    focusable = false,
                ),
        shape = cardShape,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = innerShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                val fallbackPainter = painterResource(Res.drawable.no_cover)
                AsyncImage(
                    model = seiyuu.imageUrl,
                    contentDescription = seiyuu.name,
                    contentScale = ContentScale.Crop,
                    error = fallbackPainter,
                    fallback = fallbackPainter,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Text(
                text = seiyuu.russian ?: seiyuu.name,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun CharacterAnimeRow(
    animeRole: CharacterAnimeRole,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.large
    val innerShape = nestedCornerShape(outerRadius = 16.dp, padding = 10.dp)
    val cardInteraction = remember { MutableInteractionSource() }

    OutlinedCard(
        onClick = onClick,
        interactionSource = cardInteraction,
        modifier =
            modifier
                .fillMaxWidth()
                .zenithPointerHand()
                .zenithFocusRing(
                    shape = cardShape,
                    interactionSource = cardInteraction,
                    focusable = false,
                ),
        shape = cardShape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(48.dp, 64.dp),
                shape = innerShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                val fallbackPainter = painterResource(Res.drawable.no_cover)
                AsyncImage(
                    model = animeRole.posterUrl,
                    contentDescription = animeRole.name,
                    contentScale = ContentScale.Crop,
                    error = fallbackPainter,
                    fallback = fallbackPainter,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = animeRole.russian ?: animeRole.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val role = animeRole.role
                if (!role.isNullOrBlank()) {
                    Text(
                        text = stringResource(Res.string.entity_character_role, role),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

internal fun handleCatalogTag(
    tag: CatalogTag,
    component: CharacterComponent,
) {
    when (tag) {
        is CatalogTag.Anime -> component.onOutput(CharacterComponent.Output.NavigateToAnime(AnimeId(tag.id)))
        is CatalogTag.Character -> {}
        is CatalogTag.Person -> component.onOutput(CharacterComponent.Output.NavigateToPerson(PersonId(tag.id)))
        is CatalogTag.Manga -> component.onOutput(CharacterComponent.Output.NavigateToManga(MangaId(tag.id)))
        is CatalogTag.Ranobe -> component.onOutput(CharacterComponent.Output.NavigateToManga(MangaId(tag.id)))
        is CatalogTag.ExternalUrl -> component.onOutput(CharacterComponent.Output.OpenExternalUrl(tag.url))
    }
}
