package com.pilldev.zenith.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.ui.components.ZenithGlassCard
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.bookmark_import_match_btn_select
import zenith.core.ui.generated.resources.kind_movie
import zenith.core.ui.generated.resources.kind_music
import zenith.core.ui.generated.resources.kind_ona
import zenith.core.ui.generated.resources.kind_ova
import zenith.core.ui.generated.resources.kind_special
import zenith.core.ui.generated.resources.kind_tv
import zenith.core.ui.generated.resources.no_cover

@Composable
internal fun BookmarkMatchCandidateCard(
    anime: Anime,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ZenithGlassCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val posterUrl = anime.displayPoster
            val fallbackPainter = painterResource(Res.drawable.no_cover)
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                error = fallbackPainter,
                fallback = fallbackPainter,
                modifier =
                    Modifier
                        .size(width = 60.dp, height = 90.dp)
                        .clip(MaterialTheme.shapes.small),
                contentScale = ContentScale.Crop,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = anime.russian ?: anime.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (anime.russian != null && anime.name.isNotEmpty()) {
                    Text(
                        text = anime.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    anime.kind?.let { kind ->
                        Text(
                            text = formatAnimeKind(kind),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    anime.score?.let { score ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Star,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = score,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onSelect,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.bookmark_import_match_btn_select))
                }
            }
        }
    }
}

@Composable
private fun formatAnimeKind(kind: String): String =
    when (kind.lowercase()) {
        "tv", "tv_series" -> stringResource(Res.string.kind_tv)
        "movie" -> stringResource(Res.string.kind_movie)
        "ova" -> stringResource(Res.string.kind_ova)
        "ona" -> stringResource(Res.string.kind_ona)
        "special", "tv_special" -> stringResource(Res.string.kind_special)
        "music" -> stringResource(Res.string.kind_music)
        else -> kind.replace("_", " ")
    }
