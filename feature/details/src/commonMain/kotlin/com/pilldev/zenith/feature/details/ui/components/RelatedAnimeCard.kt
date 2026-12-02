package com.pilldev.zenith.feature.details.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.relation_adaptation
import zenith.core.ui.generated.resources.relation_alternative_setting
import zenith.core.ui.generated.resources.relation_alternative_version
import zenith.core.ui.generated.resources.relation_character
import zenith.core.ui.generated.resources.relation_full_story
import zenith.core.ui.generated.resources.relation_other
import zenith.core.ui.generated.resources.relation_parent_story
import zenith.core.ui.generated.resources.relation_prequel
import zenith.core.ui.generated.resources.relation_sequel
import zenith.core.ui.generated.resources.relation_shared_characters
import zenith.core.ui.generated.resources.relation_side_story
import zenith.core.ui.generated.resources.relation_spin_off
import zenith.core.ui.generated.resources.relation_summary

@Composable
public fun RelatedAnimeCard(
    anime: Anime,
    posterUrl: String?,
    relation: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    isLowPerf: Boolean = false,
) {
    val finalUrl = posterUrl
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = MaterialTheme.shapes.large

    Column(
        modifier =
            modifier
                .width(140.dp)
                .zenithFocusRing(
                    shape = cardShape,
                    interactionSource = interactionSource,
                    focusable = false,
                ).clip(cardShape)
                .zenithPointerHand()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick,
                ),
    ) {
        ZenithAnimePoster(
            anime = anime,
            posterUrl = finalUrl,
            shape = cardShape,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.7f),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = anime.russian ?: anime.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = getLocalizedRelation(relation),
            style = MaterialTheme.typography.labelSmall,
            color = primaryColor,
        )
    }
}

@Composable
public fun getLocalizedRelation(relation: String): String =
    when (relation.lowercase()) {
        "prequel" -> stringResource(Res.string.relation_prequel)
        "sequel" -> stringResource(Res.string.relation_sequel)
        "adaptation" -> stringResource(Res.string.relation_adaptation)
        "side_story" -> stringResource(Res.string.relation_side_story)
        "parent_story" -> stringResource(Res.string.relation_parent_story)
        "full_story" -> stringResource(Res.string.relation_full_story)
        "spin_off" -> stringResource(Res.string.relation_spin_off)
        "summary" -> stringResource(Res.string.relation_summary)
        "character" -> stringResource(Res.string.relation_character)
        "alternative_setting" -> stringResource(Res.string.relation_alternative_setting)
        "alternative_version" -> stringResource(Res.string.relation_alternative_version)
        "shared_characters" -> stringResource(Res.string.relation_shared_characters)
        else -> relation.ifEmpty { stringResource(Res.string.relation_other) }
    }
