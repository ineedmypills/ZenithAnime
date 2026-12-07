package com.pilldev.zenith.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.DubbingStudio
import com.pilldev.zenith.domain.model.DubbingStudioParser
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs

@Composable
public fun DubbingStudioLogo(
    translationName: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    cutoutColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val studios = remember(translationName) {
        DubbingStudioParser.parse(translationName)
    }
    DubbingStudioLogos(
        studios = studios,
        modifier = modifier,
        size = size,
        cutoutColor = cutoutColor,
    )
}

@Composable
public fun DubbingStudioLogos(
    studios: List<DubbingStudio>,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    cutoutColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    when {
        studios.isEmpty() -> {
            StudioAvatar(
                studio = DubbingStudio(
                    id = "unknown",
                    name = "Voiceover",
                    shortName = "VO",
                ),
                size = size,
                modifier = modifier,
            )
        }
        studios.size == 1 -> {
            StudioAvatar(
                studio = studios[0],
                size = size,
                modifier = modifier,
            )
        }
        studios.size == 2 -> {
            // YouTube-style collaboration: 2 overlapping circles arranged diagonally within fixed square size
            val subSize = size * 0.68f
            val borderWidth = (size * 0.06f).coerceAtLeast(1.5.dp)

            Box(modifier = modifier.size(size)) {
                StudioAvatar(
                    studio = studios[0],
                    size = subSize,
                    modifier = Modifier.align(Alignment.TopStart),
                )
                StudioAvatar(
                    studio = studios[1],
                    size = subSize,
                    cutoutBorderColor = cutoutColor,
                    cutoutBorderWidth = borderWidth,
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
        }
        studios.size in 3..4 -> {
            // YouTube-style 2x2 grid within fixed square size
            val subSize = size * 0.48f

            Box(modifier = modifier.size(size)) {
                StudioAvatar(
                    studio = studios[0],
                    size = subSize,
                    modifier = Modifier.align(Alignment.TopStart),
                )
                StudioAvatar(
                    studio = studios[1],
                    size = subSize,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
                StudioAvatar(
                    studio = studios[2],
                    size = subSize,
                    modifier = if (studios.size == 3) {
                        Modifier.align(Alignment.BottomCenter)
                    } else {
                        Modifier.align(Alignment.BottomStart)
                    },
                )
                if (studios.size == 4) {
                    StudioAvatar(
                        studio = studios[3],
                        size = subSize,
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
        }
        else -> {
            // >4 studios: 3 avatars + "+N" overflow badge in 2x2 grid
            val subSize = size * 0.48f
            val overflowCount = studios.size - 3

            Box(modifier = modifier.size(size)) {
                StudioAvatar(
                    studio = studios[0],
                    size = subSize,
                    modifier = Modifier.align(Alignment.TopStart),
                )
                StudioAvatar(
                    studio = studios[1],
                    size = subSize,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
                StudioAvatar(
                    studio = studios[2],
                    size = subSize,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
                Box(
                    modifier = Modifier
                        .size(subSize)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+$overflowCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
public fun StudioAvatar(
    studio: DubbingStudio,
    size: Dp,
    modifier: Modifier = Modifier,
    cutoutBorderColor: Color? = null,
    cutoutBorderWidth: Dp = 0.dp,
) {
    val (containerColor, contentColor) = getStudioColorTokens(studio.id)
    val logoDrawable = studioDrawableRes(studio.id)

    val outerModifier = if (cutoutBorderColor != null && cutoutBorderWidth > 0.dp) {
        modifier
            .size(size)
            .background(cutoutBorderColor, CircleShape)
            .padding(cutoutBorderWidth)
    } else {
        modifier.size(size)
    }

    Box(
        modifier = outerModifier
            .clip(CircleShape)
            .background(containerColor)
            .border(
                width = 1.dp,
                color = contentColor.copy(alpha = 0.2f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !studio.logoFilePath.isNullOrBlank() -> {
                AsyncImage(
                    model = studio.logoFilePath,
                    contentDescription = studio.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(contentColor),
                    modifier = Modifier
                        .size(size * 0.68f)
                        .padding(1.dp),
                )
            }
            logoDrawable != null -> {
                Image(
                    painter = painterResource(logoDrawable),
                    contentDescription = studio.name,
                    colorFilter = ColorFilter.tint(contentColor),
                    modifier = Modifier
                        .size(size * 0.62f)
                        .padding(1.dp),
                )
            }
            studio.id == "subtitles" -> {
                Icon(
                    imageVector = Icons.Default.Subtitles,
                    contentDescription = studio.name,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.55f),
                )
            }
            studio.id == "dubbing" -> {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = studio.name,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.55f),
                )
            }
            studio.id == "original" -> {
                Icon(
                    imageVector = Icons.Default.Translate,
                    contentDescription = studio.name,
                    tint = contentColor,
                    modifier = Modifier.size(size * 0.55f),
                )
            }
            else -> {
                StudioMonogram(
                    studio = studio,
                    size = size,
                    contentColor = contentColor,
                )
            }
        }
    }
}

@Composable
private fun StudioMonogram(
    studio: DubbingStudio,
    size: Dp,
    contentColor: Color,
) {
    val textStyle = when {
        size < 24.dp -> MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Black,
            color = contentColor,
        )
        size < 40.dp -> MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Black,
            color = contentColor,
        )
        else -> MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Black,
            color = contentColor,
        )
    }

    Text(
        text = studio.shortName,
        style = textStyle,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun getStudioColorTokens(studioId: String): Pair<Color, Color> {
    val colorScheme = MaterialTheme.colorScheme
    return when (abs(studioId.hashCode()) % 4) {
        0 -> colorScheme.primaryContainer to colorScheme.onPrimaryContainer
        1 -> colorScheme.secondaryContainer to colorScheme.onSecondaryContainer
        2 -> colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
        else -> colorScheme.surfaceVariant to colorScheme.onSurfaceVariant
    }
}

internal fun studioDrawableRes(studioId: String): DrawableResource? = null
