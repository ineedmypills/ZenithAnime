package com.pilldev.zenith.feature.details.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.feature.details.component.DetailsComponent
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.ui.components.FeedbackAboutBottomSheet
import com.pilldev.zenith.ui.theme.DynamicPosterTheme
import com.pilldev.zenith.ui.theme.LocalIsImmersiveEnabled

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun DetailsContent(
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
    previewAnime: Anime? = null,
    previewPoster: String? = null,
    onRelatedAnimeClick: ((Anime, String?) -> Unit)? = null,
    onOpenStore: () -> Unit = {},
) {
    val state by component.models.subscribeAsState()
    val displayAnime = state.anime ?: previewAnime
    val displayPoster = state.alPosterUrl ?: previewPoster

    val detailImmersiveColor =
        state.immersiveColor?.let { Color(it.toULong()) }
            ?: displayPoster?.let { component.getCachedColorArgb(it)?.let { argb -> Color(argb.toULong()) } }
            ?: previewPoster?.let { component.getCachedColorArgb(it)?.let { argb -> Color(argb.toULong()) } }

    LaunchedEffect(animeId) {
        component.onIntent(DetailsStore.Intent.LoadDetails(animeId, previewAnime, previewPoster))
    }

    val isImmersiveEnabled = LocalIsImmersiveEnabled.current
    val finalImmersiveColor = if (isImmersiveEnabled) detailImmersiveColor else null

    val feedbackSlot by component.feedbackSlot.subscribeAsState()

    LaunchedEffect(component) {
        component.labels.collect { label ->
            when (label) {
                is DetailsStore.Label.ShowFeedbackPrompt -> {
                    component.onOpenFeedback()
                }
                is DetailsStore.Label.PlayEpisode -> {
                    onWatchClick(label.anime, label.episodeNumber, displayPoster, finalImmersiveColor)
                }
            }
        }
    }

    DynamicPosterTheme(seedColor = finalImmersiveColor) {
        DetailsScreen(
            animeId = animeId,
            component = component,
            onBack = onBack,
            onWatchClick = onWatchClick,
            onAnimeTagClick = onAnimeTagClick,
            modifier = modifier.fillMaxSize(),
            onCharacterClick = onCharacterClick,
            onPersonClick = onPersonClick,
            onMangaClick = onMangaClick,
            onExternalUrlClick = onExternalUrlClick,
            transitionKey = transitionKey,
            immersiveColor = finalImmersiveColor,
            previewAnime = displayAnime,
            previewPoster = displayPoster,
            onRelatedAnimeClick = onRelatedAnimeClick,
            onOpenStore = onOpenStore,
        )

        if (feedbackSlot.child?.instance != null) {
            FeedbackAboutBottomSheet(
                onDismissRequest = {
                    component.onDismissFeedback()
                    component.onIntent(DetailsStore.Intent.DismissFeedbackPrompt)
                },
                onPostpone = {
                    component.onDismissFeedback()
                    component.onIntent(DetailsStore.Intent.PostponeFeedbackPrompt(14))
                },
                onNeverShowAgain = {
                    component.onDismissFeedback()
                    component.onIntent(DetailsStore.Intent.DisableFeedbackPrompt)
                },
            )
        }
    }
}
