package com.pilldev.zenith.desktop.test

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass

@Composable
internal fun MinifiedHomeScreen(isRu: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val isExpanded = LocalWindowSizeClass.current.widthSizeClass != WindowWidthSizeClass.Compact

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colorScheme.background),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(if (isExpanded) 440.dp else 480.dp)
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color(0xFF0A7E8C).copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                        ),
                    ),
        )

        if (isExpanded) {
            MinifiedDesktopHomeContent(isRu)
        } else {
            MinifiedPhoneHomeContent(isRu)
        }
    }
}

@Composable
private fun MinifiedDesktopHomeContent(isRu: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val watchLabel = if (isRu) "Смотреть" else "Watch"
    val detailsLabel = if (isRu) "Подробнее" else "Details"
    val trendingLabel = if (isRu) "В тренде" else "Trending Now"
    val epsLabel = if (isRu) "12 эп." else "12 eps."

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterArtwork(
                modifier = Modifier.width(236.dp).height(344.dp),
                base = Color(0xFF0E6B6B),
                orb1 = Color(0xFF0284C7),
                orb2 = Color(0xFF38BDF8),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Content title + subtitle capsules
                Capsule(width = 290.dp, height = 30.dp, color = colorScheme.onSurface.copy(alpha = 0.9f))
                Capsule(width = 160.dp, height = 14.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.65f))

                // Real rating pill + episodes count
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "8.8",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Text(
                        text = epsLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                }

                // Genre & synopsis capsules
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Capsule(width = 66.dp, height = 11.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                    Capsule(width = 58.dp, height = 11.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                    Capsule(width = 86.dp, height = 11.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Capsule(width = 520.dp, height = 12.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    Capsule(width = 430.dp, height = 12.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Real system CTA buttons
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {},
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = watchLabel, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = {},
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = detailsLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Real section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = trendingLabel,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Poster row with capsule titles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val cards =
                listOf(
                    Triple(Color(0xFF5B21B6), Color(0xFF9333EA), Color(0xFFF43F5E)),
                    Triple(Color(0xFFBE123C), Color(0xFFE11D48), Color(0xFFF59E0B)),
                    Triple(Color(0xFF0E6B6B), Color(0xFF0284C7), Color(0xFF38BDF8)),
                    Triple(Color(0xFF1D4ED8), Color(0xFF4F46E5), Color(0xFF22D3EE)),
                    Triple(Color(0xFF065F46), Color(0xFF10B981), Color(0xFFA3E635)),
                )
            cards.forEach { (base, orb1, orb2) ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PosterArtwork(
                        modifier = Modifier.fillMaxWidth().height(250.dp),
                        base = base,
                        orb1 = orb1,
                        orb2 = orb2,
                    )
                    Capsule(width = 128.dp, height = 13.dp, color = colorScheme.onSurface.copy(alpha = 0.82f))
                    Capsule(width = 82.dp, height = 10.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                }
            }
        }
    }
}

@Composable
private fun MinifiedPhoneHomeContent(isRu: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val watchLabel = if (isRu) "Смотреть" else "Watch"
    val detailsLabel = if (isRu) "Подробнее" else "Details"
    val trendingLabel = if (isRu) "В тренде" else "Trending Now"
    val navHome = if (isRu) "Главная" else "Home"
    val navSearch = if (isRu) "Поиск" else "Search"
    val navBookmarks = if (isRu) "Закладки" else "Library"
    val navSettings = if (isRu) "Настройки" else "Settings"

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(410.dp)
                        .clip(RoundedCornerShape(26.dp)),
            ) {
                PosterArtwork(
                    modifier = Modifier.fillMaxSize(),
                    base = Color(0xFF0E6B6B),
                    orb1 = Color(0xFF0284C7),
                    orb2 = Color(0xFF38BDF8),
                    cornerRadius = 26.dp,
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors =
                                        listOf(
                                            Color.Transparent,
                                            colorScheme.background.copy(alpha = 0.65f),
                                            colorScheme.background.copy(alpha = 0.96f),
                                        ),
                                ),
                            ),
                )
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Capsule(width = 210.dp, height = 24.dp, color = colorScheme.onSurface.copy(alpha = 0.92f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = CircleShape, color = colorScheme.secondaryContainer) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "8.8",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        Capsule(width = 64.dp, height = 11.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                        Capsule(width = 70.dp, height = 11.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {},
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = watchLabel, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = {},
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = detailsLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = trendingLabel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val cards =
                    listOf(
                        Triple(Color(0xFF5B21B6), Color(0xFF9333EA), Color(0xFFF43F5E)),
                        Triple(Color(0xFFBE123C), Color(0xFFE11D48), Color(0xFFF59E0B)),
                        Triple(Color(0xFF0E6B6B), Color(0xFF0284C7), Color(0xFF38BDF8)),
                    )
                cards.forEach { (base, orb1, orb2) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PosterArtwork(
                            modifier = Modifier.fillMaxWidth().height(172.dp),
                            base = base,
                            orb1 = orb1,
                            orb2 = orb2,
                            cornerRadius = 18.dp,
                        )
                        Capsule(width = 86.dp, height = 11.dp, color = colorScheme.onSurface.copy(alpha = 0.8f))
                        Capsule(width = 56.dp, height = 9.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                    }
                }
            }
        }

        // Real bottom navigation bar with localized labels
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tabs =
                listOf(
                    Triple(Icons.Rounded.Home, navHome, true),
                    Triple(Icons.Rounded.Search, navSearch, false),
                    Triple(Icons.Outlined.BookmarkBorder, navBookmarks, false),
                    Triple(Icons.Rounded.Settings, navSettings, false),
                )
            tabs.forEach { (icon, label, selected) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(56.dp)
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(if (selected) colorScheme.secondaryContainer else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MinifiedDetailsScreen(isRu: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val typeLabel = if (isRu) "ТВ Сериал" else "TV Series"
    val statusLabel = if (isRu) "Вышел" else "Released"
    val watchLabel = if (isRu) "Смотреть" else "Watch"
    val genresLabel = if (isRu) "Жанры:" else "Genres:"
    val studioLabel = if (isRu) "Студия:" else "Studio:"

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colorScheme.background),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color(0xFF0284C7).copy(alpha = 0.25f),
                                    Color.Transparent,
                                ),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Real top bar buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(shape = CircleShape, color = colorScheme.surfaceContainerHigh, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colorScheme.onSurface)
                    }
                }
                Surface(shape = CircleShape, color = colorScheme.surfaceContainerHigh, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = colorScheme.onSurface)
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                PosterArtwork(
                    modifier = Modifier.width(206.dp).height(294.dp),
                    base = Color(0xFF0E6B6B),
                    orb1 = Color(0xFF0284C7),
                    orb2 = Color(0xFF38BDF8),
                    cornerRadius = 24.dp,
                )
            }

            // Content title + subtitle capsules
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Capsule(width = 240.dp, height = 24.dp, color = colorScheme.onSurface.copy(alpha = 0.9f))
                Capsule(width = 130.dp, height = 13.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
            }

            // Real metadata badges + favorite button
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text("9.3", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colorScheme.onSecondaryContainer)
                    }
                }
                Surface(shape = CircleShape, color = colorScheme.surfaceContainerHigh) {
                    Text(
                        text = typeLabel,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface,
                    )
                }
                Surface(shape = CircleShape, color = colorScheme.surfaceContainerHigh) {
                    Text(
                        text = statusLabel,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface,
                    )
                }
                Surface(shape = CircleShape, color = colorScheme.surfaceContainerHigh, modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Real split Watch button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = {},
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = watchLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Button(
                    onClick = {},
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }

            // Real labels + capsule values
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = genresLabel, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                    Capsule(width = 74.dp, height = 10.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Capsule(width = 62.dp, height = 10.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = studioLabel, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                    Capsule(width = 96.dp, height = 10.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant)

            // Synopsis capsules
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Capsule(width = 360.dp, height = 12.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                Capsule(width = 330.dp, height = 12.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                Capsule(width = 250.dp, height = 12.dp, color = colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            }

            // Real numbered episode buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (ep in 1..4) {
                    val active = ep == 1
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f).height(42.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$ep",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MinifiedPlayerControlsScreen(isRu: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val epLabel = if (isRu) "Эпизод 4" else "Episode 4"
    val skipLabel = if (isRu) "+85с" else "+85s"

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color(0xFF070709)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    colorScheme.primary.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: real back icon, capsule title, real episode badge, real settings icons
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Capsule(width = 160.dp, height = 16.dp, color = Color.White.copy(alpha = 0.88f))
                    }
                    Surface(shape = CircleShape, color = colorScheme.primaryContainer) {
                        Text(
                            text = epLabel,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    val topIcons = listOf(Icons.Rounded.Bookmark, Icons.Rounded.Share, Icons.Rounded.Settings)
                    topIcons.forEach { icon ->
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.1f), modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Real transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.FastRewind, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Surface(shape = CircleShape, color = colorScheme.primary, modifier = Modifier.size(76.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Pause, contentDescription = null, tint = colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                    }
                }
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f), modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f), modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Bottom seekbar + real timestamps + skip button
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(20.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier =
                                Modifier
                                    .width(120.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .width(5.dp)
                                    .height(18.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "05:25 / 23:40",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Button(
                        onClick = {},
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                            ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = skipLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Capsule(
    width: Dp,
    height: Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .width(width)
                .height(height)
                .clip(CircleShape)
                .background(color),
    )
}

@Composable
private fun PosterArtwork(
    modifier: Modifier,
    base: Color,
    orb1: Color,
    orb2: Color,
    cornerRadius: Dp = 20.dp,
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(cornerRadius)).background(base),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = orb1,
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.78f, size.height * 0.34f),
            )
            drawCircle(
                color = orb2,
                radius = size.width * 0.56f,
                center = Offset(size.width * 0.24f, size.height * 0.76f),
            )
        }
    }
}
