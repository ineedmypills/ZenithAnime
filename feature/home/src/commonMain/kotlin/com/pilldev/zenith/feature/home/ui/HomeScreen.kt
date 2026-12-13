package com.pilldev.zenith.feature.home.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.GraphQLPoster
import com.pilldev.zenith.feature.home.component.HomeComponent
import com.pilldev.zenith.feature.home.store.HomeStore
import com.pilldev.zenith.ui.components.AnimeGridItem
import com.pilldev.zenith.ui.components.CatalogProviderMissingPlaceholder
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.ZenithSystemTopBarOverlay
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.layout.isAtLeastMediumWidth
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.LocalIsDarkTheme
import com.pilldev.zenith.ui.theme.LocalIsImmersiveEnabled
import com.pilldev.zenith.ui.theme.ZenithTheme
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.section_recommendations_and_seasons
import zenith.core.ui.generated.resources.section_trending

internal fun homeGridColumnCount(
    maxWidth: Dp,
    widthSizeClass: ZenithWidthSizeClass,
): Int =
    when (widthSizeClass) {
        ZenithWidthSizeClass.Compact -> 2
        ZenithWidthSizeClass.Medium -> if (maxWidth >= 700.dp) 4 else 3
        ZenithWidthSizeClass.Expanded -> if (maxWidth >= 1000.dp) 5 else 4
        ZenithWidthSizeClass.Large -> 6
        ZenithWidthSizeClass.ExtraLarge -> 7
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun HomeScreen(
    component: HomeComponent,
    state: HomeStore.State,
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
) {
    val isImmersiveEnabled = LocalIsImmersiveEnabled.current
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val motion = MaterialTheme.zenithMotion
    val horizontalMargin by animateDpAsState(
        targetValue = widthSizeClass.horizontalMargin,
        animationSpec = motion.defaultSpatial(),
        label = "home_horizontal_margin",
    )

    ZenithScaffold(
        modifier = modifier,
        topBar = {
            ZenithSystemTopBarOverlay()
        },
    ) { scaffoldPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            val isInitialLoading =
                state.isLoading && state.heroAnime == null && state.seasonalAnime.isEmpty() && state.trendingAnime.isEmpty()
            val isDataEmpty =
                state.heroAnime == null && state.seasonalAnime.isEmpty() && state.trendingAnime.isEmpty()
            val homeDisplayMode =
                when {
                    state.isCatalogMissing -> 0
                    isInitialLoading -> 1
                    isDataEmpty -> 2
                    else -> 3
                }
            Crossfade(
                targetState = homeDisplayMode,
                animationSpec = motion.defaultEffects(),
                modifier = Modifier.fillMaxSize(),
                label = "home_crossfade",
            ) { mode ->
                when (mode) {
                    0 -> {
                        CatalogProviderMissingPlaceholder(
                            onOpenStore = component::onOpenSettings,
                            modifier = Modifier.fillMaxSize(),
                            onOpenMedia = component::onOpenDirectMedia,
                        )
                    }
                    1 -> {
                        HomeScreenSkeleton(isLowPerf = isLowPerf)
                    }
                    2 -> {
                        HomeEmptyOrErrorState(
                            error = state.error,
                            onRetry = { component.onIntent(HomeStore.Intent.LoadInitialData) },
                            onBrowseCatalog = component::onSearchClick,
                            modifier = Modifier.fillMaxSize().padding(bottom = 24.dp),
                        )
                    }
                    else -> {
                        val gridState = rememberLazyGridState()
                        val shouldLoadMore =
                            remember {
                                derivedStateOf {
                                    val total = gridState.layoutInfo.totalItemsCount
                                    val lastVisible = gridState.layoutInfo.visibleItemsInfo
                                        .lastOrNull()
                                        ?.index ?: 0
                                    total > 0 && lastVisible >= total - 4
                                }
                            }

                        LaunchedEffect(gridState) {
                            snapshotFlow { shouldLoadMore.value }
                                .collect { shouldLoad ->
                                    if (shouldLoad && !state.isLoadingMore && state.canLoadMore) {
                                        component.onIntent(HomeStore.Intent.LoadMore)
                                    }
                                }
                        }

                        val bottomPadding by animateDpAsState(
                            targetValue = com.pilldev.zenith.ui.layout.zenithBottomContentPadding(),
                            animationSpec = motion.defaultSpatial(),
                            label = "home_grid_bottom_padding",
                        )

                        val isDarkTheme = LocalIsDarkTheme.current
                        val hasHero = state.heroAnime != null
                        val showLightHeroScrim by remember(isDarkTheme, hasHero) {
                            derivedStateOf {
                                shouldShowLightHeroStatusScrim(
                                    isDarkTheme = isDarkTheme,
                                    hasHero = hasHero,
                                    firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                                )
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val columnCount = homeGridColumnCount(maxWidth = maxWidth, widthSizeClass = widthSizeClass)
                            val itemGap = if (widthSizeClass.isAtLeastExpandedWidth) 8.dp else 6.dp

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columnCount),
                                state = gridState,
                                contentPadding = PaddingValues(bottom = bottomPadding.coerceAtLeast(0.dp)),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                state.heroAnime?.let { hero ->
                                    item(
                                        key = "hero_banner_${hero.id}",
                                        span = { GridItemSpan(maxLineSpan) },
                                        contentType = "hero_banner",
                                    ) {
                                        val heroPoster = state.resolvedPosters[hero.id]?.takeIf { it.isNotBlank() }
                                        HeroBanner(
                                            anime = hero,
                                            posterUrl = heroPoster,
                                            heroColor = state.heroColor?.let { Color(it.toULong()) },
                                            isImmersiveEnabled = isImmersiveEnabled,
                                            onUpdateHeroColor = { url, color ->
                                                component.onIntent(HomeStore.Intent.UpdateHeroColor(url, color.value.toLong()))
                                            },
                                            onClick = {
                                                component.onAnimeClick(
                                                    hero.copy(poster = GraphQLPoster(originalUrl = heroPoster, previewUrl = heroPoster)),
                                                    "hero_${hero.id}",
                                                )
                                            },
                                            isLowPerf = isLowPerf,
                                        )
                                    }
                                }

                                state.error?.let { cachedError ->
                                    item(
                                        key = "home_cached_error_banner",
                                        span = { GridItemSpan(maxLineSpan) },
                                        contentType = "error_banner",
                                    ) {
                                        HomeCachedErrorBanner(
                                            error = cachedError,
                                            onRetry = { component.onIntent(HomeStore.Intent.LoadInitialData) },
                                            modifier =
                                                Modifier
                                                    .padding(horizontal = horizontalMargin, vertical = 12.dp)
                                                    .padding(top = if (state.heroAnime == null) scaffoldPadding.calculateTopPadding() else 0.dp),
                                        )
                                    }
                                }

                                if (state.trendingAnime.isNotEmpty()) {
                                    item(
                                        key = "section_trending_header",
                                        span = { GridItemSpan(maxLineSpan) },
                                        contentType = "section_header",
                                    ) {
                                        HomeSectionHeader(
                                            title = stringResource(Res.string.section_trending),
                                            onRefreshClick = { component.onIntent(HomeStore.Intent.LoadInitialData) },
                                            onBrowseAllClick = component::onSearchClick,
                                            modifier =
                                                Modifier
                                                    .padding(horizontal = horizontalMargin)
                                                    .padding(
                                                        top = if (state.heroAnime == null && state.error == null) scaffoldPadding.calculateTopPadding() + 16.dp else 24.dp,
                                                        bottom = 16.dp,
                                                    ),
                                        )
                                    }

                                    item(
                                        key = "section_trending_row",
                                        span = { GridItemSpan(maxLineSpan) },
                                        contentType = "trending_row",
                                    ) {
                                        val uniqueTrending = remember(state.trendingAnime) { state.trendingAnime.distinctBy { it.id } }
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = horizontalMargin),
                                            horizontalArrangement = Arrangement.spacedBy(if (widthSizeClass.isAtLeastMediumWidth) 16.dp else 12.dp),
                                        ) {
                                            itemsIndexed(
                                                items = uniqueTrending,
                                                key = { _, it -> it.id },
                                            ) { _, anime ->
                                                val isResolving = !state.resolvedPosters.containsKey(anime.id)
                                                val posterUrl = state.resolvedPosters[anime.id]?.takeIf { it.isNotBlank() }
                                                AnimeCardSmall(
                                                    anime = anime,
                                                    posterUrl = posterUrl,
                                                    onClick = {
                                                        component.onAnimeClick(
                                                            anime.copy(poster = GraphQLPoster(originalUrl = posterUrl, previewUrl = posterUrl)),
                                                            "trending_${anime.id}",
                                                        )
                                                    },
                                                    isLowPerf = isLowPerf,
                                                    isLoading = isResolving,
                                                    modifier =
                                                        Modifier.animateItem(
                                                            placementSpec = motion.defaultSpatial(),
                                                            fadeInSpec = motion.defaultEffects(),
                                                            fadeOutSpec = motion.defaultEffects(),
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (state.seasonalAnime.isNotEmpty()) {
                                    item(
                                        key = "section_seasonal_header",
                                        span = { GridItemSpan(maxLineSpan) },
                                        contentType = "section_header",
                                    ) {
                                        HomeSectionHeader(
                                            title = stringResource(Res.string.section_recommendations_and_seasons),
                                            onRefreshClick = if (state.trendingAnime.isEmpty()) {
                                                { component.onIntent(HomeStore.Intent.LoadInitialData) }
                                            } else {
                                                null
                                            },
                                            onBrowseAllClick = component::onSearchClick,
                                            modifier =
                                                Modifier
                                                    .padding(horizontal = horizontalMargin)
                                                    .padding(top = 36.dp, bottom = 16.dp),
                                        )
                                    }

                                    val uniqueSeasonal = state.seasonalAnime.distinctBy { it.id }
                                    itemsIndexed(
                                        items = uniqueSeasonal,
                                        key = { _, it -> it.id },
                                    ) { index, anime ->
                                        val col = index % columnCount
                                        val startPad = if (col == 0) horizontalMargin else itemGap
                                        val endPad = if (col == columnCount - 1) horizontalMargin else itemGap
                                        val transitionKey = "seasonal_${anime.id}"
                                        val isResolving = !state.resolvedPosters.containsKey(anime.id)
                                        val posterUrl = state.resolvedPosters[anime.id]?.takeIf { it.isNotBlank() }
                                        Box(
                                            modifier =
                                                Modifier
                                                    .animateItem(
                                                        placementSpec = motion.defaultSpatial(),
                                                        fadeInSpec = motion.defaultEffects(),
                                                        fadeOutSpec = motion.defaultEffects(),
                                                    ).padding(start = startPad, end = endPad, top = 6.dp, bottom = 6.dp),
                                        ) {
                                            AnimeGridItem(
                                                anime = anime,
                                                posterUrl = posterUrl,
                                                transitionKey = transitionKey,
                                                onClick = {
                                                    component.onAnimeClick(
                                                        anime.copy(poster = GraphQLPoster(originalUrl = posterUrl, previewUrl = posterUrl)),
                                                        transitionKey,
                                                    )
                                                },
                                                isLowPerf = isLowPerf,
                                                isLoading = isResolving,
                                            )
                                        }
                                    }
                                }

                                if (state.isLoadingMore) {
                                    item(
                                        key = "home_loading_more",
                                        span = { GridItemSpan(maxLineSpan) },
                                        contentType = "loading",
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(32.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(48.dp),
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                                                strokeCap = StrokeCap.Round,
                                                gapSize = ProgressIndicatorDefaults.CircularIndicatorTrackGapSize,
                                            )
                                        }
                                    }
                                }
                            }

                            HomeLightHeroStatusScrim(
                                visible = showLightHeroScrim,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }
                    }
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun HomeScreenFormFactorPreview() {
    val sampleList =
        persistentListOf(
            CanonicalAnimeFixtures.HORIMIYA,
            CanonicalAnimeFixtures.NEVERLAND,
            CanonicalAnimeFixtures.BOCCHI,
        )
    val sampleState =
        HomeStore.State(
            heroAnime = CanonicalAnimeFixtures.BOCCHI,
            trendingAnime = sampleList,
            seasonalAnime = sampleList,
            resolvedPosters =
                persistentMapOf(
                    CanonicalAnimeFixtures.HORIMIYA.id to (CanonicalAnimeFixtures.HORIMIYA.displayPoster ?: ""),
                    CanonicalAnimeFixtures.NEVERLAND.id to (CanonicalAnimeFixtures.NEVERLAND.displayPoster ?: ""),
                    CanonicalAnimeFixtures.BOCCHI.id to (CanonicalAnimeFixtures.BOCCHI.displayPoster ?: ""),
                ),
            canLoadMore = false,
        )
    val previewComponent =
        remember(sampleState) {
            object : HomeComponent {
                override val models: Value<HomeStore.State> = MutableValue(sampleState)
                override val labels: Flow<HomeStore.Label> = emptyFlow()

                override fun onIntent(intent: HomeStore.Intent) = Unit

                override fun onSearchClick() = Unit

                override fun onOpenSettings() = Unit

                override fun onOpenDirectMedia(
                    urlOrPath: String,
                    title: String,
                ) = Unit

                override fun onAnimeClick(
                    anime: Anime,
                    transitionKey: String,
                ) = Unit
            }
        }
    ZenithTheme {
        HomeScreen(
            component = previewComponent,
            state = sampleState,
            isLowPerf = true,
        )
    }
}
