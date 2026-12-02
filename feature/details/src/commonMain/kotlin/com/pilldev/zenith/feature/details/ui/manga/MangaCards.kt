package com.pilldev.zenith.feature.details.ui.manga

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.CharacterId
import com.pilldev.zenith.domain.model.PersonId
import com.pilldev.zenith.feature.details.component.MangaComponent
import com.pilldev.zenith.ui.components.CatalogTag
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.nestedCornerShape
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_watch

@Composable
internal fun RelatedAnimeWatchCard(
    relation: String,
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.large
    val innerShape = nestedCornerShape(outerRadius = 16.dp, padding = 10.dp)
    val buttonInteraction = remember { MutableInteractionSource() }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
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
                modifier = Modifier.size(52.dp, 72.dp),
                shape = innerShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                val poster = anime.displayPoster ?: anime.posterUrl
                ZenithAnimePoster(
                    anime = anime,
                    posterUrl = poster,
                    shape = innerShape,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.russianTitle ?: anime.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (relation.isNotBlank()) {
                    Text(
                        text = relation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Button(
                onClick = onClick,
                interactionSource = buttonInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = CircleShape,
                            interactionSource = buttonInteraction,
                            focusable = false,
                        ),
            ) {
                Text(stringResource(Res.string.action_watch))
            }
        }
    }
}

internal fun handleCatalogTag(
    tag: CatalogTag,
    component: MangaComponent,
) {
    when (tag) {
        is CatalogTag.Anime -> component.onOutput(MangaComponent.Output.NavigateToAnime(AnimeId(tag.id)))
        is CatalogTag.Character -> component.onOutput(MangaComponent.Output.NavigateToCharacter(CharacterId(tag.id)))
        is CatalogTag.Person -> component.onOutput(MangaComponent.Output.NavigateToPerson(PersonId(tag.id)))
        is CatalogTag.Manga -> {}
        is CatalogTag.Ranobe -> {}
        is CatalogTag.ExternalUrl -> component.onOutput(MangaComponent.Output.OpenExternalUrl(tag.url))
    }
}
