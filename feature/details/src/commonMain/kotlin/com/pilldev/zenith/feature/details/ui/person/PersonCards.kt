package com.pilldev.zenith.feature.details.ui.person

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.PersonVoiceRole
import com.pilldev.zenith.domain.model.PersonWork
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.theme.nestedCornerShape
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.entity_character
import zenith.core.ui.generated.resources.no_cover
import zenith.core.ui.generated.resources.person_in_anime

@Composable
internal fun VoiceRoleCard(
    role: PersonVoiceRole,
    onCharacterClick: () -> Unit,
    onAnimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.large
    val innerShape = nestedCornerShape(outerRadius = 16.dp, padding = 10.dp)
    val charInteraction = remember { MutableInteractionSource() }
    val animeInteraction = remember { MutableInteractionSource() }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .zenithFocusRing(
                        shape = innerShape,
                        interactionSource = charInteraction,
                        focusable = false,
                    ).clip(innerShape)
                    .zenithPointerHand()
                    .clickable(
                        interactionSource = charInteraction,
                        indication = ripple(),
                        onClick = onCharacterClick,
                    ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(48.dp, 60.dp),
                    shape = innerShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    val fallbackPainter = painterResource(Res.drawable.no_cover)
                    AsyncImage(
                        model = role.characterImageUrl,
                        contentDescription = role.characterName,
                        contentScale = ContentScale.Crop,
                        error = fallbackPainter,
                        fallback = fallbackPainter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column {
                    Text(
                        text = role.characterRussian ?: role.characterName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.entity_character),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .zenithFocusRing(
                        shape = innerShape,
                        interactionSource = animeInteraction,
                        focusable = false,
                    ).clip(innerShape)
                    .zenithPointerHand()
                    .clickable(
                        interactionSource = animeInteraction,
                        indication = ripple(),
                        onClick = onAnimeClick,
                    ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(48.dp, 60.dp),
                    shape = innerShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    val fallbackPainter = painterResource(Res.drawable.no_cover)
                    AsyncImage(
                        model = role.animePosterUrl,
                        contentDescription = role.animeName,
                        contentScale = ContentScale.Crop,
                        error = fallbackPainter,
                        fallback = fallbackPainter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column {
                    Text(
                        text = role.animeRussian ?: role.animeName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.person_in_anime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PersonWorkCard(
    work: PersonWork,
    onAnimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.large
    val innerShape = nestedCornerShape(outerRadius = 16.dp, padding = 10.dp)
    val cardInteraction = remember { MutableInteractionSource() }

    OutlinedCard(
        onClick = onAnimeClick,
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
                    model = work.animePosterUrl,
                    contentDescription = work.animeName,
                    contentScale = ContentScale.Crop,
                    error = fallbackPainter,
                    fallback = fallbackPainter,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = work.animeRussian ?: work.animeName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val role = work.role
                if (!role.isNullOrBlank()) {
                    Text(
                        text = role,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
