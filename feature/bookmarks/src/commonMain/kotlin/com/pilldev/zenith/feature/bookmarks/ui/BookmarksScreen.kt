package com.pilldev.zenith.feature.bookmarks.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.GraphQLPoster
import com.pilldev.zenith.feature.bookmarks.component.BookmarksComponent
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStore
import com.pilldev.zenith.ui.components.AnimeGridItem
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.layout.ZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.rememberNavigationSuiteType
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.ZenithTheme
import com.pilldev.zenith.ui.theme.zenithMotion
import io.github.kmpbits.skeletal.SkeletonContainer
import io.github.kmpbits.skeletal.SkeletonShape
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.action_browse_catalog
import zenith.core.ui.generated.resources.bookmarks_empty
import zenith.core.ui.generated.resources.error_loading
import zenith.core.ui.generated.resources.nothing_found
import zenith.core.ui.generated.resources.retry
import zenith.core.ui.generated.resources.status_all
import zenith.core.ui.generated.resources.status_completed
import zenith.core.ui.generated.resources.status_dropped
import zenith.core.ui.generated.resources.status_on_hold
import zenith.core.ui.generated.resources.status_planned
import zenith.core.ui.generated.resources.status_watching

internal fun bookmarksGridMinSize(widthSizeClass: ZenithWidthSizeClass): Dp =
    when (widthSizeClass) {
        ZenithWidthSizeClass.Compact -> 156.dp
        ZenithWidthSizeClass.Medium -> 172.dp
        ZenithWidthSizeClass.Expanded -> 184.dp
        ZenithWidthSizeClass.Large,
        ZenithWidthSizeClass.ExtraLarge,
        -> 200.dp
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun BookmarksScreen(
    component: BookmarksComponent,
    state: BookmarksStore.State,
    @Suppress("UNUSED_PARAMETER")
    filteredBookmarks: List<BookmarkItem>,
    isLowPerf: Boolean,
    modifier: Modifier = Modifier,
) {
    val categories =
        listOf(
            "all" to stringResource(Res.string.status_all),
            "watching" to stringResource(Res.string.status_watching),
            "planned" to stringResource(Res.string.status_planned),
            "completed" to stringResource(Res.string.status_completed),
            "dropped" to stringResource(Res.string.status_dropped),
            "on_hold" to stringResource(Res.string.status_on_hold),
        )

    val initialIndex =
        remember {
            categories.indexOfFirst { it.first == state.selectedStatus }.coerceAtLeast(0)
        }
    val pagerState =
        rememberPagerState(
            initialPage = initialIndex,
            pageCount = { categories.size },
        )
    val coroutineScope = rememberCoroutineScope()
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val motion = MaterialTheme.zenithMotion

    LaunchedEffect(pagerState.currentPage) {
        val targetCode = categories[pagerState.currentPage].first
        if (state.selectedStatus != targetCode) {
            component.onIntent(BookmarksStore.Intent.FilterByStatus(targetCode))
        }
    }

    LaunchedEffect(state.selectedStatus) {
        val targetIndex = categories.indexOfFirst { it.first == state.selectedStatus }
        if (targetIndex >= 0 && pagerState.currentPage != targetIndex) {
            pagerState.animateScrollToPage(targetIndex, animationSpec = motion.defaultSpatial())
        }
    }

    ZenithScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BookmarksHeader(
                categories = categories,
                selectedTabIndex = pagerState.currentPage,
                bookmarks = state.bookmarks,
                onTabSelect = { index ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index, animationSpec = motion.defaultSpatial())
                    }
                },
                isLowPerf = isLowPerf,
            )
        },
    ) { padding ->
        val bottomPadding by animateDpAsState(
            targetValue = com.pilldev.zenith.ui.layout.zenithBottomContentPadding(),
            animationSpec = motion.defaultSpatial(),
            label = "bookmarks_bottom_padding",
        )
        val horizontalPadding by animateDpAsState(
            targetValue = widthSizeClass.horizontalMargin,
            animationSpec = motion.defaultSpatial(),
            label = "bookmarks_horizontal_padding",
        )
        val safeTopPadding = (padding.calculateTopPadding() + 8.dp).coerceAtLeast(0.dp)
        val safeBottomPadding = bottomPadding.coerceAtLeast(0.dp)
        val safeHorizontalPadding = horizontalPadding.coerceAtLeast(0.dp)
        val gridMinSize = bookmarksGridMinSize(widthSizeClass)

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val categoryCode = categories[page].first
            val pageBookmarks =
                remember(state.bookmarks, categoryCode) {
                    if (categoryCode == "all") {
                        state.bookmarks
                    } else {
                        state.bookmarks.filter { it.status == categoryCode }
                    }
                }

            when {
                state.isLoading && state.bookmarks.isEmpty() -> {
                    BookmarksSkeletonGrid(
                        isLowPerf = isLowPerf,
                        gridMinSize = gridMinSize,
                        contentPadding =
                            PaddingValues(
                                start = safeHorizontalPadding,
                                end = safeHorizontalPadding,
                                top = safeTopPadding,
                                bottom = safeBottomPadding,
                            ),
                    )
                }

                state.error != null && state.bookmarks.isEmpty() -> {
                    BookmarksErrorState(
                        error = state.error,
                        onRetry = { component.onIntent(BookmarksStore.Intent.LoadBookmarks) },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(
                                    top = safeTopPadding,
                                    bottom = safeBottomPadding,
                                    start = safeHorizontalPadding,
                                    end = safeHorizontalPadding,
                                ),
                    )
                }

                state.bookmarks.isEmpty() -> {
                    BookmarkEmptyState(
                        text = stringResource(Res.string.bookmarks_empty),
                        isLowPerf = isLowPerf,
                        actionLabel = stringResource(Res.string.action_browse_catalog),
                        onActionClick = component::onNavigateToSearch,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(
                                    top = safeTopPadding,
                                    bottom = safeBottomPadding,
                                    start = safeHorizontalPadding,
                                    end = safeHorizontalPadding,
                                ),
                    )
                }

                pageBookmarks.isEmpty() -> {
                    BookmarkEmptyState(
                        text = stringResource(Res.string.nothing_found),
                        isLowPerf = isLowPerf,
                        actionLabel = stringResource(Res.string.status_all),
                        onActionClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(0, animationSpec = motion.defaultSpatial())
                            }
                        },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(
                                    top = safeTopPadding,
                                    bottom = safeBottomPadding,
                                    start = safeHorizontalPadding,
                                    end = safeHorizontalPadding,
                                ),
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = gridMinSize),
                        contentPadding =
                            PaddingValues(
                                start = safeHorizontalPadding,
                                end = safeHorizontalPadding,
                                top = safeTopPadding,
                                bottom = safeBottomPadding,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (state.error != null) {
                            item(
                                key = "bookmarks_inline_error",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                BookmarksInlineErrorBanner(
                                    message = state.error,
                                    onRetry = { component.onIntent(BookmarksStore.Intent.LoadBookmarks) },
                                )
                            }
                        }

                        val uniqueBookmarks = pageBookmarks.distinctBy { it.anime.id }
                        items(
                            items = uniqueBookmarks,
                            key = { it.anime.id },
                            contentType = { "bookmark_grid_item" },
                        ) { item ->
                            val transitionKey = "bookmarks_${item.anime.id}"
                            Box(
                                modifier =
                                    Modifier.animateItem(
                                        placementSpec = motion.defaultSpatial(),
                                        fadeInSpec = motion.fastEffects(),
                                        fadeOutSpec = motion.fastEffects(),
                                    ),
                            ) {
                                val customPoster = state.resolvedPosters[item.anime.id]
                                val isResolving = !state.resolvedPosters.containsKey(item.anime.id)
                                AnimeGridItem(
                                    anime = item.anime,
                                    posterUrl = customPoster,
                                    transitionKey = transitionKey,
                                    onClick = {
                                        component.onAnimeClick(
                                            item.anime.copy(
                                                poster =
                                                    GraphQLPoster(
                                                        originalUrl = customPoster,
                                                        previewUrl = customPoster,
                                                    ),
                                            ),
                                            transitionKey,
                                        )
                                    },
                                    isLowPerf = isLowPerf,
                                    isLoading = isResolving,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarksSkeletonGrid(
    isLowPerf: Boolean,
    gridMinSize: Dp,
    contentPadding: PaddingValues,
) {
    val staticBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    SkeletonContainer(
        loading = !isLowPerf,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = gridMinSize),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(count = 8, key = { it }) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                                .clip(MaterialTheme.shapes.large)
                                .then(
                                    if (isLowPerf) {
                                        Modifier.background(staticBgColor)
                                    } else {
                                        Modifier.skeleton(SkeletonShape.Auto)
                                    },
                                ),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.85f)
                                .height(16.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .then(
                                    if (isLowPerf) {
                                        Modifier.background(staticBgColor)
                                    } else {
                                        Modifier.skeleton(SkeletonShape.Auto)
                                    },
                                ),
                    )
                }
            }
        }
    }
}

@Composable
private fun BookmarksErrorState(
    error: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val retryInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.testTag("bookmarks_error_state"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Text(
                text = stringResource(Res.string.error_loading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (error.isNotBlank()) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                interactionSource = retryInteraction,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = MaterialTheme.shapes.large,
                            interactionSource = retryInteraction,
                            focusable = false,
                        ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(Res.string.retry))
            }
        }
    }
}

@Composable
private fun BookmarksInlineErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val retryInteraction = remember { MutableInteractionSource() }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = message.ifBlank { stringResource(Res.string.error_loading) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onRetry,
                interactionSource = retryInteraction,
                modifier =
                    Modifier
                        .minimumInteractiveComponentSize()
                        .zenithPointerHand()
                        .zenithFocusRing(
                            shape = MaterialTheme.shapes.large,
                            interactionSource = retryInteraction,
                            focusable = false,
                        ),
            ) {
                Text(
                    text = stringResource(Res.string.retry),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun BookmarksScreenFormFactorPreview() {
    val sampleBookmarks =
        persistentListOf(
            BookmarkItem(anime = CanonicalAnimeFixtures.HORIMIYA, status = "watching"),
            BookmarkItem(anime = CanonicalAnimeFixtures.NEVERLAND, status = "completed"),
            BookmarkItem(anime = CanonicalAnimeFixtures.BOCCHI, status = "planned"),
        )
    val sampleState =
        BookmarksStore.State(
            bookmarks = sampleBookmarks,
            selectedStatus = "all",
            resolvedPosters =
                persistentMapOf(
                    CanonicalAnimeFixtures.HORIMIYA.id to (CanonicalAnimeFixtures.HORIMIYA.displayPoster ?: ""),
                    CanonicalAnimeFixtures.NEVERLAND.id to (CanonicalAnimeFixtures.NEVERLAND.displayPoster ?: ""),
                    CanonicalAnimeFixtures.BOCCHI.id to (CanonicalAnimeFixtures.BOCCHI.displayPoster ?: ""),
                ),
        )
    val previewComponent =
        remember(sampleState) {
            object : BookmarksComponent {
                override val models: Value<BookmarksStore.State> = MutableValue(sampleState)
                override val labels: Flow<BookmarksStore.Label> = emptyFlow()

                override fun onIntent(intent: BookmarksStore.Intent) = Unit

                override fun onNavigateToSettings() = Unit

                override fun onNavigateToSearch() = Unit

                override fun onAnimeClick(
                    anime: Anime,
                    transitionKey: String,
                ) = Unit
            }
        }
    ZenithTheme {
        BookmarksScreen(
            component = previewComponent,
            state = sampleState,
            filteredBookmarks = sampleBookmarks,
            isLowPerf = true,
        )
    }
}
