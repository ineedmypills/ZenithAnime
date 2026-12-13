package com.pilldev.zenith.feature.details.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.VideoSource
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.ui.components.ZenithAnimePoster
import com.pilldev.zenith.ui.components.ZenithPosterDefaults
import com.pilldev.zenith.ui.components.ZenithSplitButton
import com.pilldev.zenith.ui.components.ZenithTooltip
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isCompactHeight
import com.pilldev.zenith.ui.motion.LocalNavAnimatedContentScope
import com.pilldev.zenith.ui.motion.LocalSharedTransitionScope
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.PaletteExtractor
import com.pilldev.zenith.ui.theme.zenithMotion
import io.github.kmpbits.skeletal.SkeletalScope
import io.github.kmpbits.skeletal.SkeletonShape
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.back_content_description
import zenith.core.ui.generated.resources.share_content_description
import zenith.core.ui.generated.resources.soon
import zenith.core.ui.generated.resources.watch_button

/**
 * Desktop cinema 2-column layout for the anime details screen.
 *
 * Glassmorphism dose cap: Adheres strictly to the R-10 maximum of 1-2 blurred chrome surfaces.
 * The layout uses a single background blurred poster with a gradient scrim, while all content cards,
 * sidebars, and actions use non-blurred solid surfaces (Surface/Card tokens) without stacking haze effects.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun SkeletalScope.DetailsDesktopLayout(
    detail: Anime,
    state: DetailsStore.State,
    displayPoster: String?,
    isLoading: Boolean,
    isLowPerf: Boolean,
    detailPrimary: Color,
    onDetailPrimary: Color,
    detailContainer: Color,
    isBookmarked: Boolean,
    bookmarkStatus: String?,
    isAnons: Boolean,
    uiAlpha: Float,
    transitionKey: String?,
    scrollValue: () -> Int,
    onBack: () -> Unit,
    showShareDialog: Boolean,
    onShareClick: () -> Unit,
    onDismissShareDialog: () -> Unit,
    isDownloadManagerOpen: Boolean,
    onPosterClick: () -> Unit,
    onPosterBoundsChanged: (Rect) -> Unit = {},
    onWatchClick: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onBookmarkStatusChange: (String?) -> Unit,
    onOpenStore: () -> Unit,
    onAnimeTagClick: (Int) -> Unit,
    onCharacterClick: (Int) -> Unit,
    onPersonClick: (Int) -> Unit,
    onMangaClick: (Int) -> Unit,
    onExternalUrlClick: (String) -> Unit,
    onRelatedAnimeClick: ((Anime, String?) -> Unit)?,
    onRetry: () -> Unit,
    onSelectTorrentRelease: (VideoSource?) -> Unit,
    onPlayTorrentEpisode: (Anime, Int, VideoSource) -> Unit,
    onUpdateImmersiveColor: ((String, Color) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val sharedTransitionScope = LocalSharedTransitionScope.current
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val density = LocalDensity.current
    val widthSizeClass = LocalZenithWidthSizeClass.current
    val windowSizeClass = LocalWindowSizeClass.current
    val viewportHeight = LocalDetailsViewportHeight.current
    val isShortHeight = shouldUseShortHeightDetailsLayout(viewportHeight, windowSizeClass.isCompactHeight)
    val posterShape = MaterialTheme.shapes.extraLarge
    val motion = MaterialTheme.zenithMotion
    val spatialBoundsSpec = motion.defaultSpatial<Rect>()

    val horizontalMargin = widthSizeClass.horizontalMargin
    val leftColumnWidth = calculateDesktopLeftColumnWidth(viewportHeight, isShortHeight)

    Box(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(if (isShortHeight) 280.dp else 420.dp)) {
            AsyncImage(
                model = displayPoster,
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (!isLowPerf) {
                                alpha = (0.35f - (scrollValue() / 1500f)).coerceIn(0.08f, 0.35f)
                            }
                        }.then(if (!isLowPerf) Modifier.blur(32.dp) else Modifier),
                contentScale = ContentScale.Crop,
                alpha = 0.35f,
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
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                        MaterialTheme.colorScheme.background,
                                    ),
                            ),
                        ),
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            val backInteraction = remember { MutableInteractionSource() }
            val shareInteraction = remember { MutableInteractionSource() }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            horizontal = horizontalMargin,
                            vertical = if (isShortHeight) 8.dp else 12.dp,
                        ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val backLabel = stringResource(Res.string.back_content_description)
                ZenithTooltip(text = backLabel) {
                    IconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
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
                val shareLabel = stringResource(Res.string.share_content_description)
                ZenithTooltip(text = shareLabel) {
                    IconButton(
                        onClick = onShareClick,
                        interactionSource = shareInteraction,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        modifier =
                            Modifier
                                .zenithPointerHand()
                                .zenithFocusRing(
                                    shape = CircleShape,
                                    interactionSource = shareInteraction,
                                    focusable = false,
                                ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = shareLabel,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1200.dp)
                            .padding(horizontal = horizontalMargin)
                            .graphicsLayer { alpha = uiAlpha },
                    horizontalArrangement = Arrangement.spacedBy(if (isShortHeight) 24.dp else 36.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.width(leftColumnWidth),
                    ) {
                        val posterInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(ZenithPosterDefaults.ASPECT_RATIO)
                                    .zenithFocusRing(
                                        shape = posterShape,
                                        interactionSource = posterInteraction,
                                        focusable = false,
                                    ).graphicsLayer {
                                        shadowElevation = with(density) { if (isLowPerf) 3.dp.toPx() else 12.dp.toPx() }
                                        shape = posterShape
                                        clip = true
                                    }.clip(posterShape)
                                    .onGloballyPositioned { onPosterBoundsChanged(it.boundsInRoot()) }
                                    .zenithPointerHand()
                                    .clickable(
                                        interactionSource = posterInteraction,
                                        indication = ripple(),
                                        onClick = onPosterClick,
                                    ),
                        ) {
                            ZenithAnimePoster(
                                anime = detail,
                                posterUrl = displayPoster,
                                contentScale = ContentScale.Crop,
                                shape = posterShape,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (sharedTransitionScope != null && animatedContentScope != null && !isLowPerf) {
                                                with(sharedTransitionScope) {
                                                    Modifier.sharedBounds(
                                                        rememberSharedContentState(key = transitionKey ?: "anime_${detail.id}"),
                                                        animatedVisibilityScope = animatedContentScope,
                                                        boundsTransform = { _, _ -> spatialBoundsSpec },
                                                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop),
                                                        clipInOverlayDuringTransition = OverlayClip(posterShape),
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            },
                                        ).then(
                                            if (isLoading && displayPoster.isNullOrBlank()) {
                                                Modifier.skeleton(SkeletonShape.Auto)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                onSuccess = { stateResult ->
                                    if (onUpdateImmersiveColor != null && displayPoster != null) {
                                        val color = PaletteExtractor.extractPalette(stateResult.result.image)
                                        if (color != null) {
                                            onUpdateImmersiveColor.invoke(displayPoster, color)
                                        }
                                    }
                                },
                            )
                        }

                        if (!isShortHeight) {
                            Spacer(modifier = Modifier.height(20.dp))
                            DetailsDesktopPrimaryActions(
                                detail = detail,
                                state = state,
                                isAnons = isAnons,
                                isDownloadManagerOpen = isDownloadManagerOpen,
                                detailPrimary = detailPrimary,
                                onDetailPrimary = onDetailPrimary,
                                onWatchClick = onWatchClick,
                                onOpenDownloadManager = onOpenDownloadManager,
                                onOpenStore = onOpenStore,
                                onSelectTorrentRelease = onSelectTorrentRelease,
                                onPlayTorrentEpisode = onPlayTorrentEpisode,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = detail.russian ?: detail.name,
                            style =
                                if (isShortHeight) {
                                    LocalEmphasizedTypography.current.headlineMedium
                                } else {
                                    LocalEmphasizedTypography.current.headlineLarge
                                },
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = if (isLoading) Modifier.skeleton(SkeletonShape.Auto) else Modifier,
                        )

                        val secondaryTitle =
                            remember(detail) {
                                if (!detail.russian.isNullOrBlank() && detail.name != detail.russian) {
                                    detail.name
                                } else {
                                    ""
                                }
                            }
                        if (secondaryTitle.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = secondaryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = if (isLoading) Modifier.skeleton(SkeletonShape.Auto) else Modifier,
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isShortHeight) 10.dp else 14.dp))

                        DetailsBadgesSection(
                            anime = detail,
                            isBookmarked = isBookmarked,
                            bookmarkStatus = bookmarkStatus,
                            onBookmarkStatusChange = onBookmarkStatusChange,
                            detailPrimary = detailPrimary,
                            onDetailPrimary = onDetailPrimary,
                            detailContainer = detailContainer,
                            showShareDialog = showShareDialog,
                            onDismissShareDialog = onDismissShareDialog,
                        )

                        if (isShortHeight) {
                            Spacer(modifier = Modifier.height(12.dp))
                            DetailsDesktopPrimaryActions(
                                detail = detail,
                                state = state,
                                isAnons = isAnons,
                                isDownloadManagerOpen = isDownloadManagerOpen,
                                detailPrimary = detailPrimary,
                                onDetailPrimary = onDetailPrimary,
                                onWatchClick = onWatchClick,
                                onOpenDownloadManager = onOpenDownloadManager,
                                onOpenStore = onOpenStore,
                                onSelectTorrentRelease = onSelectTorrentRelease,
                                onPlayTorrentEpisode = onPlayTorrentEpisode,
                            )
                        }

                        val currentError = state.error
                        if (isLoading && state.anime == null) {
                            DetailsSkeletonLoading()
                        } else if (currentError != null && state.anime == null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            DetailsErrorCard(error = currentError, onRetry = onRetry)
                        } else {
                            DetailsAnimeInfoSection(
                                detail = detail,
                                state = state,
                                detailPrimary = detailPrimary,
                                isLowPerf = isLowPerf,
                                onAnimeTagClick = onAnimeTagClick,
                                onCharacterClick = onCharacterClick,
                                onPersonClick = onPersonClick,
                                onMangaClick = onMangaClick,
                                onExternalUrlClick = onExternalUrlClick,
                                onRelatedAnimeClick = onRelatedAnimeClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsDesktopPrimaryActions(
    detail: Anime,
    state: DetailsStore.State,
    isAnons: Boolean,
    isDownloadManagerOpen: Boolean,
    detailPrimary: Color,
    onDetailPrimary: Color,
    onWatchClick: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onOpenStore: () -> Unit,
    onSelectTorrentRelease: (VideoSource?) -> Unit,
    onPlayTorrentEpisode: (Anime, Int, VideoSource) -> Unit,
) {
    if (isAnons) {
        Button(
            onClick = onWatchClick,
            modifier = Modifier.fillMaxWidth(),
            enabled = false,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = detailPrimary,
                    contentColor = onDetailPrimary,
                ),
        ) {
            Text(
                text = stringResource(Res.string.soon),
                style = LocalEmphasizedTypography.current.labelLarge,
            )
        }
    } else {
        ZenithSplitButton(
            onClick = onWatchClick,
            onSecondaryClick = onOpenDownloadManager,
            text = stringResource(Res.string.watch_button),
            enabled = state.hasVideoProvider,
            expanded = isDownloadManagerOpen,
            modifier = Modifier.fillMaxWidth(),
            containerColor = detailPrimary,
            contentColor = onDetailPrimary,
        )
    }

    if (state.playbackMode == PlaybackMode.TORRENTS) {
        Spacer(modifier = Modifier.height(16.dp))
        DetailsTorrentReleasesSection(
            anime = detail,
            releases = state.torrentReleases,
            selectedRelease = state.selectedTorrentRelease,
            isLoading = state.isTorrentReleasesLoading,
            onSelectRelease = onSelectTorrentRelease,
            onPlayEpisode = onPlayTorrentEpisode,
        )
    }

    if (!state.hasVideoProvider && !isAnons) {
        Spacer(modifier = Modifier.height(12.dp))
        DetailsMissingProviderCard(onOpenStore = onOpenStore)
    }
}

internal fun shouldUseShortHeightDetailsLayout(
    viewportHeight: androidx.compose.ui.unit.Dp,
    isCompactHeight: Boolean,
): Boolean = viewportHeight < 620.dp || isCompactHeight

internal fun calculateDesktopLeftColumnWidth(
    viewportHeight: androidx.compose.ui.unit.Dp,
    isShortHeight: Boolean,
): androidx.compose.ui.unit.Dp =
    if (isShortHeight) {
        (viewportHeight * 0.40f).coerceIn(148.dp, 220.dp)
    } else {
        300.dp
    }
