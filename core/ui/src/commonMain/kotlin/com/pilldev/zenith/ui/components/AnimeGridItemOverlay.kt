package com.pilldev.zenith.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pilldev.zenith.domain.model.Anime
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.episodes_label_format
import zenith.core.ui.generated.resources.kind_movie
import zenith.core.ui.generated.resources.kind_music
import zenith.core.ui.generated.resources.kind_ona
import zenith.core.ui.generated.resources.kind_ova
import zenith.core.ui.generated.resources.kind_special
import zenith.core.ui.generated.resources.kind_tv
import zenith.core.ui.generated.resources.status_anons
import zenith.core.ui.generated.resources.status_ongoing
import zenith.core.ui.generated.resources.status_released

public fun formatAnimeScore(rawScore: String?): String? {
    val trimmed = rawScore?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val numeric = trimmed.replace(',', '.').toDoubleOrNull() ?: return trimmed
    if (numeric <= 0.0) return null
    val rounded = (numeric * 100.0).roundToInt() / 100.0
    val formatted = rounded.toString()
    return if (formatted.endsWith(".0")) {
        formatted
    } else {
        formatted
    }
}

@Composable
private fun getEpisodesLabel(anime: Anime): String {
    val total = if (anime.episodes != 0) anime.episodes.toString() else "?"
    val aired = anime.episodesAired ?: 0
    return stringResource(Res.string.episodes_label_format, aired, total)
}

@Composable
private fun formatKind(kind: String): String =
    when (kind.lowercase()) {
        "tv" -> stringResource(Res.string.kind_tv)
        "movie" -> stringResource(Res.string.kind_movie)
        "ova" -> stringResource(Res.string.kind_ova)
        "ona" -> stringResource(Res.string.kind_ona)
        "special" -> stringResource(Res.string.kind_special)
        "music" -> stringResource(Res.string.kind_music)
        else -> kind
    }

@Composable
private fun formatStatus(status: String): String =
    when (status.lowercase()) {
        "ongoing" -> stringResource(Res.string.status_ongoing)
        "anons" -> stringResource(Res.string.status_anons)
        "released" -> stringResource(Res.string.status_released)
        else -> status
    }

@Composable
private fun CountryAndAgeInfoRow(
    anime: Anime,
    modifier: Modifier = Modifier,
) {
    val kindStr = anime.kind?.let { formatKind(it) }
    val statusStr = anime.status?.let { formatStatus(it) }
    val text = listOfNotNull(kindStr, statusStr).joinToString(" • ")
    if (text.isNotEmpty()) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.92f),
            modifier = modifier,
        )
    }
}

@Composable
fun AnimeGridItemOverlay(
    anime: Anime,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        val badgeSurface = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
        val scoreText = formatAnimeScore(anime.score)
        if (scoreText != null) {
            Box(
                modifier =
                    Modifier
                        .padding(12.dp)
                        .align(Alignment.TopEnd)
                        .height(28.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(badgeSurface),
            ) {
                Row(
                    modifier =
                        Modifier
                            .padding(horizontal = 10.dp)
                            .align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = com.pilldev.zenith.ui.theme.ZenithGold,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = scoreText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.BottomStart)
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f),
                                    MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f),
                                ),
                        ),
                    ),
        )

        val epLabel = getEpisodesLabel(anime)
        Box(
            modifier =
                Modifier
                    .padding(12.dp)
                    .align(Alignment.TopStart)
                    .height(28.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(badgeSurface),
        ) {
            Text(
                text = epLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier =
                    Modifier
                        .padding(horizontal = 10.dp)
                        .align(Alignment.Center),
            )
        }

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
        ) {
            CountryAndAgeInfoRow(
                anime = anime,
                modifier = Modifier.padding(bottom = 4.dp),
            )

            Text(
                text = anime.russian ?: anime.name,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}
