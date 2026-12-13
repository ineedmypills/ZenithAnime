package com.pilldev.zenith.feature.details.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.Genre
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.model.Studio
import com.pilldev.zenith.feature.details.component.DetailsComponent
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.feature.details.ui.components.DownloadManagerPanel
import com.pilldev.zenith.feature.details.ui.components.FullScreenPosterDialog
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.ZenithSplitButton
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.layout.isAtLeastExpandedWidth
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.LocalEmphasizedTypography
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.ZenithTheme
import com.pilldev.zenith.ui.theme.zenithMotion
import io.github.kmpbits.skeletal.SkeletonContainer
import io.github.kmpbits.skeletal.SkeletonShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.default_anime_title
import zenith.core.ui.generated.resources.soon
import zenith.core.ui.generated.resources.watch_button

internal val LocalDetailsViewportHeight: ProvidableCompositionLocal<Dp> = compositionLocalOf { 800.dp }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun DetailsScreen(
    animeId: Int,
    component: DetailsComponent,
    onBack: () -> Unit,
    onWatchClick: (Anime, Int, String?, Color?) -> Unit,
    onAnimeTagClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onCharacterClick: (Int) -> Unit = {},
    onPersonClick: (Int) -> Unit = {},
    onMangaClick: (Int) -> Unit = {},
    onExternalUrlClick: (String) -> Unit = {},
    transitionKey: String? = null,
    immersiveColor: Color? = null,
    previewAnime: Anime? = null,
    previewPoster: String? = null,
    onRelatedAnimeClick: ((Anime, String?) -> Unit)? = null,
    onOpenStore: () -> Unit = {},
) {
    val state by component.models.subscribeAsState()
    val isLowPerf = LocalIsLowPerf.current
    val downloadManagerSlot by component.downloadManagerSlot.subscribeAsState()

    val defaultTitle = stringResource(Res.string.default_anime_title)
    val isLoading = state.isLoading || (state.anime == null && previewAnime == null && state.error == null)
    val detail = state.anime ?: previewAnime ?: Anime(id = animeId, name = defaultTitle, russian = defaultTitle)
    val displayPoster = state.resolvedPosterUrl ?: previewPoster

    val isBookmarked = state.isBookmarked
    val bookmarkStatus = state.bookmarkStatus

    var showShareDialog by rememberSaveable { mutableStateOf(false) }
    var showFullScreenPoster by rememberSaveable { mutableStateOf(false) }
    var posterBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    val detailPrimary = MaterialTheme.colorScheme.primary
    val onDetailPrimary = MaterialTheme.colorScheme.onPrimary
    val detailContainer = MaterialTheme.colorScheme.secondaryContainer

    SkeletonContainer(
        loading = isLoading,
        modifier = modifier.fillMaxSize(),
    ) {
        val scrollState = rememberScrollState()

        val motion = MaterialTheme.zenithMotion
        val uiAlpha by animateFloatAsState(
            targetValue = if (showFullScreenPoster) 0f else 1f,
            animationSpec = if (isLowPerf) snap() else motion.defaultEffects(),
            label = "details_ui_alpha",
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthSizeClass = LocalZenithWidthSizeClass.current
            val isExpanded = widthSizeClass.isAtLeastExpandedWidth
            val horizontalMargin = widthSizeClass.horizontalMargin
            val isShortHeight = maxHeight < 620.dp
            val watchClick =
                remember(detail, displayPoster, immersiveColor) {
                    { onWatchClick(detail, 1, displayPoster, immersiveColor) }
                }
            val isAnons = detail.status?.lowercase() == "anons"

            CompositionLocalProvider(LocalDetailsViewportHeight provides maxHeight) {
                ZenithScaffold(
                    modifier = Modifier.fillMaxSize(),
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(bottom = padding.calculateBottomPadding())
                                    .verticalScroll(scrollState, enabled = !showFullScreenPoster),
                        ) {
                            if (isExpanded) {
                                DetailsDesktopLayout(
                                    detail = detail,
                                    state = state,
                                    displayPoster = displayPoster,
                                    isLoading = isLoading,
                                    isLowPerf = isLowPerf,
                                    detailPrimary = detailPrimary,
                                    onDetailPrimary = onDetailPrimary,
                                    detailContainer = detailContainer,
                                    isBookmarked = isBookmarked,
                                    bookmarkStatus = bookmarkStatus,
                                    isAnons = isAnons,
                                    uiAlpha = uiAlpha,
                                    transitionKey = transitionKey,
                                    scrollValue = { scrollState.value },
                                    onBack = onBack,
                                    showShareDialog = showShareDialog,
                                    onShareClick = { showShareDialog = true },
                                    onDismissShareDialog = { showShareDialog = false },
                                    isDownloadManagerOpen = downloadManagerSlot.child != null,
                                    onPosterClick = { showFullScreenPoster = true },
                                    onPosterBoundsChanged = { posterBounds = it },
                                    onWatchClick = watchClick,
                                    onOpenDownloadManager = { component.onOpenDownloadManager() },
                                    onBookmarkStatusChange = { status ->
                                        component.onIntent(DetailsStore.Intent.UpdateBookmarkStatus(detail, status))
                                    },
                                    onOpenStore = onOpenStore,
                                    onAnimeTagClick = onAnimeTagClick,
                                    onCharacterClick = onCharacterClick,
                                    onPersonClick = onPersonClick,
                                    onMangaClick = onMangaClick,
                                    onExternalUrlClick = onExternalUrlClick,
                                    onRelatedAnimeClick = onRelatedAnimeClick,
                                    onRetry = {
                                        component.onIntent(
                                            DetailsStore.Intent.LoadDetails(
                                                animeId = animeId,
                                                previewAnime = previewAnime,
                                                previewPoster = previewPoster,
                                            ),
                                        )
                                    },
                                    onSelectTorrentRelease = { release ->
                                        component.onIntent(DetailsStore.Intent.SelectTorrentRelease(release))
                                    },
                                    onPlayTorrentEpisode = { targetAnime, epNum, release ->
                                        component.onIntent(
                                            DetailsStore.Intent.PlayTorrentEpisode(
                                                anime = targetAnime,
                                                episodeNumber = epNum,
                                                release = release,
                                            ),
                                        )
                                    },
                                    onUpdateImmersiveColor =
                                        if (immersiveColor == null) {
                                            { url, color ->
                                                component.onIntent(DetailsStore.Intent.UpdateImmersiveColor(url, color.value.toLong()))
                                            }
                                        } else {
                                            null
                                        },
                                )
                            } else {
                                DetailsHeroHeader(
                                    scrollValue = { scrollState.value },
                                    displayPoster = displayPoster,
                                    animeId = animeId,
                                    animeName = detail.russian ?: detail.name,
                                    transitionKey = transitionKey,
                                    detailPrimary = detailPrimary,
                                    isLowPerf = isLowPerf,
                                    onBack = onBack,
                                    onShareClick = { showShareDialog = true },
                                    posterModifier =
                                        if (isLoading && displayPoster.isNullOrBlank()) {
                                            Modifier.skeleton(SkeletonShape.Auto)
                                        } else {
                                            Modifier
                                        },
                                    onPosterClick = { showFullScreenPoster = true },
                                    onPosterBoundsChanged = { posterBounds = it },
                                    onUpdateImmersiveColor =
                                        if (immersiveColor == null) {
                                            { url, color ->
                                                component.onIntent(DetailsStore.Intent.UpdateImmersiveColor(url, color.value.toLong()))
                                            }
                                        } else {
                                            null
                                        },
                                )

                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 1040.dp)
                                                .padding(horizontal = horizontalMargin)
                                                .graphicsLayer { alpha = uiAlpha },
                                    ) {
                                        Text(
                                            text = detail.russian ?: detail.name,
                                            style = if (isShortHeight) {
                                                LocalEmphasizedTypography.current.headlineMedium
                                            } else {
                                                LocalEmphasizedTypography.current.headlineLarge
                                            },
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = if (isLoading) Modifier.skeleton(SkeletonShape.Auto) else Modifier,
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        val secondaryTitle =
                                            remember(detail) {
                                                if (!detail.russian.isNullOrBlank() && detail.name != detail.russian) {
                                                    detail.name
                                                } else {
                                                    ""
                                                }
                                            }
                                        if (secondaryTitle.isNotEmpty()) {
                                            Text(
                                                text = secondaryTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium,
                                                modifier = if (isLoading) Modifier.skeleton(SkeletonShape.Auto) else Modifier,
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(if (isShortHeight) 16.dp else 24.dp))

                                        Box(
                                            modifier =
                                                if (isLoading) {
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .clip(MaterialTheme.shapes.small)
                                                        .skeleton(SkeletonShape.Auto)
                                                } else {
                                                    Modifier
                                                },
                                        ) {
                                            DetailsBadgesSection(
                                                anime = detail,
                                                isBookmarked = isBookmarked,
                                                bookmarkStatus = bookmarkStatus,
                                                onBookmarkStatusChange = { status ->
                                                    component.onIntent(DetailsStore.Intent.UpdateBookmarkStatus(detail, status))
                                                },
                                                detailPrimary = detailPrimary,
                                                onDetailPrimary = onDetailPrimary,
                                                detailContainer = detailContainer,
                                                showShareDialog = showShareDialog,
                                                onDismissShareDialog = { showShareDialog = false },
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(if (isShortHeight) 16.dp else 28.dp))

                                        Box(
                                            modifier =
                                                if (isLoading) {
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(52.dp)
                                                        .clip(MaterialTheme.shapes.extraLarge)
                                                        .skeleton(SkeletonShape.Auto)
                                                } else {
                                                    Modifier
                                                },
                                        ) {
                                            if (isAnons) {
                                                Button(
                                                    onClick = watchClick,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                    shape = CircleShape,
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
                                                    onClick = watchClick,
                                                    onSecondaryClick = { component.onOpenDownloadManager() },
                                                    text = stringResource(Res.string.watch_button),
                                                    enabled = state.hasVideoProvider,
                                                    expanded = downloadManagerSlot.child != null,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    containerColor = detailPrimary,
                                                    contentColor = onDetailPrimary,
                                                )
                                            }
                                        }

                                        if (state.playbackMode == PlaybackMode.TORRENTS) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            DetailsTorrentReleasesSection(
                                                anime = detail,
                                                releases = state.torrentReleases,
                                                selectedRelease = state.selectedTorrentRelease,
                                                isLoading = state.isTorrentReleasesLoading,
                                                onSelectRelease = { release ->
                                                    component.onIntent(DetailsStore.Intent.SelectTorrentRelease(release))
                                                },
                                                onPlayEpisode = { targetAnime, epNum, release ->
                                                    component.onIntent(
                                                        DetailsStore.Intent.PlayTorrentEpisode(
                                                            anime = targetAnime,
                                                            episodeNumber = epNum,
                                                            release = release,
                                                        ),
                                                    )
                                                },
                                            )
                                        }

                                        if (!state.hasVideoProvider && !isAnons) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            DetailsMissingProviderCard(onOpenStore = onOpenStore)
                                        }

                                        val currentError = state.error
                                        if (isLoading && state.anime == null) {
                                            DetailsSkeletonLoading()
                                        } else if (currentError != null && state.anime == null) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            DetailsErrorCard(
                                                error = currentError,
                                                onRetry = {
                                                    component.onIntent(
                                                        DetailsStore.Intent.LoadDetails(
                                                            animeId = animeId,
                                                            previewAnime = previewAnime,
                                                            previewPoster = previewPoster,
                                                        ),
                                                    )
                                                },
                                            )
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
            }
        }

        if (downloadManagerSlot.child != null) {
            DownloadManagerPanel(
                animeId = animeId,
                animeName = detail.name,
                russianName = detail.russian,
                mainPosterUrl = displayPoster,
                relatedAnimes = state.relatedAnime,
                component = component,
                onDismissRequest = { component.onDismissDownloadManager() },
                primaryColor = detailPrimary,
                relatedPosters = state.relatedPosters,
            )
        }

        FullScreenPosterDialog(
            visible = showFullScreenPoster,
            anime = detail,
            posterUrl = displayPoster,
            sourceBounds = posterBounds,
            onDismiss = { showFullScreenPoster = false },
        )
    }
}

@FormFactorPreviews
@Composable
private fun DetailsScreenPreview() {
    val sampleAnime =
        Anime(
            id = 52991,
            name = "Sousou no Frieren",
            russian = "Провожающая в последний путь Фрирен",
            kind = "tv",
            score = "9.3",
            status = "released",
            episodes = 28,
            episodesAired = 28,
            description = "После победы над Королём демонов эльфийка-маг Фрирен отправляется в путешествие.",
            genres = listOf(Genre(1, "Adventure", "Приключения"), Genre(2, "Drama", "Драма"), Genre(3, "Fantasy", "Фэнтези")),
            studios = listOf(Studio(1, "Madhouse")),
        )
    val previewComponent =
        remember(sampleAnime) {
            object : DetailsComponent {
                override val models: Value<DetailsStore.State> =
                    MutableValue(
                        DetailsStore.State(
                            anime = sampleAnime,
                            isLoading = false,
                            hasVideoProvider = true,
                        ),
                    )
                override val downloadManagerSlot: Value<ChildSlot<*, DetailsComponent.DownloadManagerChild>> =
                    MutableValue(ChildSlot<Any, DetailsComponent.DownloadManagerChild>(null))
                override val feedbackSlot: Value<ChildSlot<*, DetailsComponent.FeedbackChild>> =
                    MutableValue(ChildSlot<Any, DetailsComponent.FeedbackChild>(null))
                override val labels: Flow<DetailsStore.Label> = emptyFlow()
                override val downloads: Flow<List<DownloadItem>> = emptyFlow()

                override suspend fun getSources(
                    animeId: Int,
                    animeName: String,
                    russianName: String?,
                ): SourceFetchResult = SourceFetchResult(emptyList(), hasFailures = false)

                override fun addDownload(
                    animeId: Int,
                    episodeNumber: Int,
                    animeName: String,
                    russianName: String?,
                    voiceoverName: String,
                    sourceType: String,
                    videoUrl: String,
                ) {}

                override fun deleteDownload(
                    seasonId: Int,
                    episodeNumber: Int,
                ) {}

                override fun onOpenDownloadManager() {}

                override fun onDismissDownloadManager() {}

                override fun onOpenFeedback() {}

                override fun onDismissFeedback() {}

                override fun onIntent(intent: DetailsStore.Intent) {}
            }
        }
    ZenithTheme {
        DetailsScreen(
            animeId = sampleAnime.id,
            component = previewComponent,
            onBack = {},
            onWatchClick = { _, _, _, _ -> },
            onAnimeTagClick = {},
            previewAnime = sampleAnime,
        )
    }
}
