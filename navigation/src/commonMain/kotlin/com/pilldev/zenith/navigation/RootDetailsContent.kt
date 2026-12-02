package com.pilldev.zenith.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.GraphQLPoster
import com.pilldev.zenith.feature.details.ui.DetailsContent

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
public fun RootDetailsContent(
    child: RootComponent.Child.Details,
    component: RootComponent,
    modifier: Modifier = Modifier,
) {
    val previewAnime =
        if (child.previewName != null || child.previewPoster != null) {
            Anime(
                id = child.animeId,
                name = child.previewName ?: "",
                russian = child.previewName,
                poster = child.previewPoster?.let { GraphQLPoster(originalUrl = it, previewUrl = it) },
                posterUrl = child.previewPoster,
            )
        } else {
            null
        }

    DetailsContent(
        animeId = child.animeId,
        transitionKey = child.transitionKey,
        previewPoster = child.previewPoster,
        previewAnime = previewAnime,
        component = child.component,
        onBack = { component.onBack() },
        onWatchClick = { anime, initialEpisode, _, _ ->
            component.navigateToPlayer(
                animeId = anime.id,
                animeName = anime.name,
                russianName = anime.russian,
                initialEpisode = initialEpisode,
                kind = anime.kind,
                status = anime.status,
                totalEpisodes = anime.episodes,
                episodesAired = anime.episodesAired,
            )
        },
        onAnimeTagClick = { tagId -> component.navigateToDetails(tagId, null) },
        onRelatedAnimeClick = { anime, poster ->
            val p = poster ?: anime.displayPoster ?: anime.posterUrl ?: anime.poster?.originalUrl
            component.navigateToDetails(
                animeId = anime.id,
                transitionKey = "related_${anime.id}",
                previewPoster = p,
                previewName = anime.russian ?: anime.name,
            )
        },
        onCharacterClick = { characterId -> component.navigateToCharacter(characterId) },
        onPersonClick = { personId -> component.navigateToPerson(personId) },
        onMangaClick = { mangaId -> component.navigateToManga(mangaId) },
        onExternalUrlClick = { url -> component.openExternalUrl(url) },
        onOpenStore = { component.navigateToProviderSettings("community") },
        modifier = modifier,
    )
}
