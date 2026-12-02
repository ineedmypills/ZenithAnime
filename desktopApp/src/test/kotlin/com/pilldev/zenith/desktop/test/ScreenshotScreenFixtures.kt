package com.pilldev.zenith.desktop.test

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.BookmarkItem
import com.pilldev.zenith.domain.model.CanonicalAnimeFixtures
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.EpisodeSource
import com.pilldev.zenith.domain.model.Genre
import com.pilldev.zenith.domain.model.GraphQLPoster
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.model.Studio
import com.pilldev.zenith.feature.bookmarks.component.BookmarksComponent
import com.pilldev.zenith.feature.bookmarks.store.BookmarksStore
import com.pilldev.zenith.feature.bookmarks.ui.BookmarksScreen
import com.pilldev.zenith.feature.details.component.DetailsComponent
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.feature.details.ui.DetailsScreen
import com.pilldev.zenith.feature.home.component.HomeComponent
import com.pilldev.zenith.feature.home.store.HomeStore
import com.pilldev.zenith.feature.home.ui.HomeScreen
import com.pilldev.zenith.feature.onboarding.component.OnboardingComponent
import com.pilldev.zenith.feature.onboarding.store.OnboardingStore
import com.pilldev.zenith.feature.onboarding.ui.OnboardingContent
import com.pilldev.zenith.feature.player.model.AspectRatioMode
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.feature.player.ui.PlayerControlsOverlay
import com.pilldev.zenith.feature.player.ui.PlayerEpisodeSheet
import com.pilldev.zenith.feature.search.component.SearchComponent
import com.pilldev.zenith.feature.search.store.SearchStore
import com.pilldev.zenith.feature.search.ui.SearchScreen
import com.pilldev.zenith.feature.settings.component.SettingsComponent
import com.pilldev.zenith.feature.settings.ui.SettingsMainScreen
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

internal data class ScreenshotScreenSpec(
    val id: String,
    val content: @Composable () -> Unit,
)

internal object ScreenshotScreenFixtures {
    private val SAMPLE_LIST =
        persistentListOf(
            CanonicalAnimeFixtures.HORIMIYA,
            CanonicalAnimeFixtures.NEVERLAND,
            CanonicalAnimeFixtures.BOCCHI,
        )

    private val SAMPLE_POSTERS =
        persistentMapOf(
            CanonicalAnimeFixtures.HORIMIYA.id to (CanonicalAnimeFixtures.HORIMIYA.displayPoster ?: ""),
            CanonicalAnimeFixtures.NEVERLAND.id to (CanonicalAnimeFixtures.NEVERLAND.displayPoster ?: ""),
            CanonicalAnimeFixtures.BOCCHI.id to (CanonicalAnimeFixtures.BOCCHI.displayPoster ?: ""),
        )

    fun preloadUrls(): List<String> =
        listOfNotNull(
            CanonicalAnimeFixtures.HORIMIYA.displayPoster,
            CanonicalAnimeFixtures.NEVERLAND.displayPoster,
            CanonicalAnimeFixtures.BOCCHI.displayPoster,
            "https://example.com/system/animes/original/52991.jpg",
            "https://example.com/system/animes/preview/52991.jpg",
        )

    fun buildAll(settingsComponent: SettingsComponent): List<ScreenshotScreenSpec> =
        listOf(
            homeSpec(),
            searchSpec(),
            bookmarksSpec(),
            detailsSpec(),
            ScreenshotScreenSpec("settings") {
                SettingsMainScreen(
                    component = settingsComponent,
                    onNavigateToBookmarkImport = {},
                    onNavigateToMemoryManagement = {},
                    onNavigateToProviderSettings = {},
                )
            },
            onboardingSpec(),
            playerControlsSpec(),
            playerEpisodesSpec(),
        )

    private fun homeSpec(): ScreenshotScreenSpec {
        val heroBocchi =
            CanonicalAnimeFixtures.BOCCHI.copy(
                description =
                    "Застенчивая и одинокая школьница Хитори Гото мечтает о популярности в рок-группе. " +
                        "Она годами оттачивает игру на гитаре в одиночестве, пока случайная встреча не приводит её в «Жгут».",
                genres =
                    listOf(
                        Genre(1, "Comedy", "Комедия"),
                        Genre(2, "Music", "Музыка"),
                        Genre(3, "Slice of Life", "Повседневность"),
                    ),
            )
        val state =
            HomeStore.State(
                heroAnime = heroBocchi,
                trendingAnime = SAMPLE_LIST,
                seasonalAnime = SAMPLE_LIST,
                resolvedPosters = SAMPLE_POSTERS,
                canLoadMore = false,
            )
        val component =
            object : HomeComponent {
                override val models: Value<HomeStore.State> = MutableValue(state)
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
        return ScreenshotScreenSpec("home") {
            HomeScreen(component = component, state = state, isLowPerf = true)
        }
    }

    private fun searchSpec(): ScreenshotScreenSpec {
        val state =
            SearchStore.State(
                searchResults = SAMPLE_LIST,
                resolvedPosters = SAMPLE_POSTERS,
                query = "Bocchi",
                hasSearched = true,
            )
        val component =
            object : SearchComponent {
                override val models: Value<SearchStore.State> = MutableValue(state)
                override val filtersSlot: Value<ChildSlot<*, SearchComponent.FiltersChild>> =
                    MutableValue(ChildSlot<Any, SearchComponent.FiltersChild>(null))

                override fun onIntent(intent: SearchStore.Intent) = Unit

                override fun onOpenFilters() = Unit

                override fun onDismissFilters() = Unit

                override fun onOpenSettings() = Unit

                override fun onAnimeClick(
                    anime: Anime,
                    transitionKey: String,
                ) = Unit
            }
        return ScreenshotScreenSpec("search") {
            SearchScreen(component = component, state = state, isLowPerf = true)
        }
    }

    private fun bookmarksSpec(): ScreenshotScreenSpec {
        val bookmarks =
            persistentListOf(
                BookmarkItem(anime = CanonicalAnimeFixtures.HORIMIYA, status = "watching"),
                BookmarkItem(anime = CanonicalAnimeFixtures.NEVERLAND, status = "completed"),
                BookmarkItem(anime = CanonicalAnimeFixtures.BOCCHI, status = "planned"),
            )
        val state =
            BookmarksStore.State(
                bookmarks = bookmarks,
                selectedStatus = "all",
                resolvedPosters = SAMPLE_POSTERS,
            )
        val component =
            object : BookmarksComponent {
                override val models: Value<BookmarksStore.State> = MutableValue(state)
                override val labels: Flow<BookmarksStore.Label> = emptyFlow()

                override fun onIntent(intent: BookmarksStore.Intent) = Unit

                override fun onNavigateToSettings() = Unit

                override fun onNavigateToSearch() = Unit

                override fun onAnimeClick(
                    anime: Anime,
                    transitionKey: String,
                ) = Unit
            }
        return ScreenshotScreenSpec("bookmarks") {
            BookmarksScreen(
                component = component,
                state = state,
                filteredBookmarks = bookmarks,
                isLowPerf = true,
            )
        }
    }

    private fun detailsSpec(): ScreenshotScreenSpec {
        val anime = sampleDetailsAnime()
        val component = fakeDetailsComponent(anime)
        return ScreenshotScreenSpec("details") {
            DetailsScreen(
                animeId = anime.id,
                component = component,
                onBack = {},
                onWatchClick = { _, _, _, _ -> },
                onAnimeTagClick = {},
                previewAnime = anime,
            )
        }
    }

    private fun sampleDetailsAnime(): Anime =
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
            poster =
                GraphQLPoster(
                    originalUrl = "https://example.com/system/animes/original/52991.jpg",
                    previewUrl = "https://example.com/system/animes/preview/52991.jpg",
                ),
            genres = listOf(Genre(1, "Adventure", "Приключения"), Genre(2, "Drama", "Драма"), Genre(3, "Fantasy", "Фэнтези")),
            studios = listOf(Studio(1, "Madhouse")),
        )

    private fun fakeDetailsComponent(anime: Anime): DetailsComponent =
        object : DetailsComponent {
            override val models: Value<DetailsStore.State> =
                MutableValue(
                    DetailsStore.State(
                        anime = anime,
                        resolvedPosterUrl = anime.displayPoster,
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
            ) = Unit

            override fun deleteDownload(
                seasonId: Int,
                episodeNumber: Int,
            ) = Unit

            override fun onOpenDownloadManager() = Unit

            override fun onDismissDownloadManager() = Unit

            override fun onOpenFeedback() = Unit

            override fun onDismissFeedback() = Unit

            override fun onIntent(intent: DetailsStore.Intent) = Unit
        }

    private fun onboardingSpec(): ScreenshotScreenSpec {
        val component =
            object : OnboardingComponent {
                override val models: Value<OnboardingStore.State> = MutableValue(OnboardingStore.State())
                override val labels: Flow<OnboardingStore.Label> = emptyFlow()

                override fun onIntent(intent: OnboardingStore.Intent) = Unit

                override fun getGoogleAuthUrl(): String? = null
            }
        return ScreenshotScreenSpec("onboarding") {
            OnboardingContent(component = component, onNavigateToHome = {})
        }
    }

    private fun playerControlsSpec(): ScreenshotScreenSpec =
        ScreenshotScreenSpec("player_controls") {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                PlayerControlsOverlay(
                    state =
                        PlayerStore.State(
                            animeId = 1,
                            currentEpisodeNumber = 4,
                            totalEpisodes = 12,
                        ),
                    isPlaying = true,
                    currentPosition = 325_000L,
                    duration = 1_420_000L,
                    playbackSpeed = 1.0f,
                    russianName = "Провожающая в последний путь Фрирен",
                    animeName = "Sousou no Frieren",
                    aspectRatioMode = AspectRatioMode.FIT,
                    isLocked = false,
                    showLockHint = false,
                    seekSession = null,
                    onBack = {},
                    onTogglePlay = {},
                    onSeekTo = {},
                    onRewind10 = {},
                    onForward10 = {},
                    onPreviousEpisode = {},
                    onNextEpisode = {},
                    onToggleAspectRatio = {},
                    onToggleLock = {},
                    onSelectMode = {},
                )
            }
        }

    private fun playerEpisodesSpec(): ScreenshotScreenSpec =
        ScreenshotScreenSpec("player_episodes") {
            PlayerEpisodeSheet(
                currentEpisode = 4,
                episodes =
                    persistentListOf(
                        EpisodeSource(number = 1, url = ""),
                        EpisodeSource(number = 2, url = ""),
                        EpisodeSource(number = 3, url = ""),
                        EpisodeSource(number = 4, url = ""),
                        EpisodeSource(number = 5, url = ""),
                        EpisodeSource(number = 6, url = ""),
                    ),
                totalEpisodes = 12,
                watchedPositions = persistentMapOf(1 to 1_380_000L, 2 to 1_390_000L),
                episodeDurations = persistentMapOf(1 to 1_400_000L, 2 to 1_400_000L),
                onEpisodeSelected = {},
                onDismissRequest = {},
            )
        }
}
