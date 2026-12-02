package com.pilldev.zenith.feature.details.ui.manga

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.domain.model.AnimeId
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.feature.details.component.MangaComponent
import com.pilldev.zenith.feature.details.ui.DetailsEntityEmptyCard
import com.pilldev.zenith.feature.details.ui.DetailsEntityLoadingSkeleton
import com.pilldev.zenith.feature.details.ui.DetailsErrorCard
import com.pilldev.zenith.ui.components.CatalogText
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.back_content_description
import zenith.core.ui.generated.resources.entity_details_description
import zenith.core.ui.generated.resources.entity_manga
import zenith.core.ui.generated.resources.error_loading
import zenith.core.ui.generated.resources.manga_open_source
import zenith.core.ui.generated.resources.manga_score_format
import zenith.core.ui.generated.resources.manga_watch_adaptations
import zenith.core.ui.generated.resources.no_cover

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun MangaScreen(
    component: MangaComponent,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()
    val horizontalMargin = LocalZenithWidthSizeClass.current.horizontalMargin
    val backInteraction = remember { MutableInteractionSource() }
    val openTopInteraction = remember { MutableInteractionSource() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.manga?.russian ?: state.manga?.name ?: stringResource(Res.string.entity_manga),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    val backLabel = stringResource(Res.string.back_content_description)
                    ZenithTooltip(text = backLabel) {
                        IconButton(
                            onClick = { component.onOutput(MangaComponent.Output.NavigateBack) },
                            interactionSource = backInteraction,
                            modifier =
                                Modifier
                                    .zenithPointerHand()
                                    .zenithFocusRing(
                                        shape = CircleShape,
                                        interactionSource = backInteraction,
                                        focusable = false,
                                    ),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                actions = {
                    val url = state.manga?.externalUrl
                    if (!url.isNullOrBlank()) {
                        val openLabel = stringResource(Res.string.manga_open_source)
                        ZenithTooltip(text = openLabel) {
                            IconButton(
                                onClick = { component.onOutput(MangaComponent.Output.OpenExternalUrl(url)) },
                                interactionSource = openTopInteraction,
                                modifier =
                                    Modifier
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = CircleShape,
                                            interactionSource = openTopInteraction,
                                            focusable = false,
                                        ),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = openLabel,
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val manga = state.manga
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        DetailsEntityLoadingSkeleton(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 1040.dp)
                                    .padding(horizontal = horizontalMargin, vertical = 16.dp),
                        )
                    }
                }

                state.error != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = horizontalMargin),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetailsErrorCard(
                            error = state.error ?: stringResource(Res.string.error_loading),
                            onRetry = component::onRefresh,
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                }

                manga != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp),
                            contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(118.dp, 168.dp),
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        val fallbackPainter = painterResource(Res.drawable.no_cover)
                                        AsyncImage(
                                            model = manga.imageUrl,
                                            contentDescription = manga.name,
                                            contentScale = ContentScale.Crop,
                                            error = fallbackPainter,
                                            fallback = fallbackPainter,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }

                                    MangaMetadata(manga = manga, modifier = Modifier.weight(1f))
                                }
                            }

                            item {
                                MangaContentSections(manga = manga, component = component)
                            }

                            if (manga.externalUrl.isNotBlank()) {
                                item {
                                    val openBottomInteraction = remember { MutableInteractionSource() }
                                    OutlinedButton(
                                        onClick = { component.onOutput(MangaComponent.Output.OpenExternalUrl(manga.externalUrl)) },
                                        interactionSource = openBottomInteraction,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .zenithPointerHand()
                                                .zenithFocusRing(
                                                    shape = CircleShape,
                                                    interactionSource = openBottomInteraction,
                                                    focusable = false,
                                                ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(Res.string.manga_open_source))
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = horizontalMargin),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetailsEntityEmptyCard(
                            onRetry = component::onRefresh,
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MangaContentSections(
    manga: Manga,
    component: MangaComponent,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (manga.relatedAnime.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(Res.string.manga_watch_adaptations),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                val isExpanded = LocalZenithWidthSizeClass.current.isAtLeastExpandedWidth
                val adaptations =
                    remember(manga.relatedAnime) {
                        manga.relatedAnime.mapNotNull { rel ->
                            rel.anime?.let { anime ->
                                rel.relationRussian.ifBlank { rel.relation } to anime
                            }
                        }
                    }
                if (isExpanded && adaptations.size > 1) {
                    adaptations.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { (relation, anime) ->
                                RelatedAnimeWatchCard(
                                    relation = relation,
                                    anime = anime,
                                    onClick = { component.onOutput(MangaComponent.Output.NavigateToAnime(AnimeId(anime.id))) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    adaptations.forEach { (relation, anime) ->
                        RelatedAnimeWatchCard(
                            relation = relation,
                            anime = anime,
                            onClick = { component.onOutput(MangaComponent.Output.NavigateToAnime(AnimeId(anime.id))) },
                        )
                    }
                }
            }
        }

        val description = manga.description
        if (!description.isNullOrBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.entity_details_description),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CatalogText(
                    text = description,
                    onTagAction = { tag -> handleCatalogTag(tag, component) },
                )
            }
        }
    }
}

@Composable
private fun MangaMetadata(
    manga: Manga,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = manga.russian ?: manga.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (manga.russian != null && manga.russian != manga.name) {
            Text(
                text = manga.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val kind = manga.kind
        if (!kind.isNullOrBlank()) {
            Text(
                text = kind,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (manga.score != null) {
            Text(
                text = stringResource(Res.string.manga_score_format, manga.score.toString()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
