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

    fun buildAll(
        settingsComponent: SettingsComponent,
        localeCode: String = "ru",
        minified: Boolean = false,
    ): List<ScreenshotScreenSpec> {
        val isRu = localeCode == "ru"
        return listOf(
            homeSpec(isRu, minified),
            searchSpec(isRu, minified),
            bookmarksSpec(isRu, minified),
            detailsSpec(isRu, minified),
            ScreenshotScreenSpec("settings") {
                SettingsMainScreen(
                    component = settingsComponent,
                    onNavigateToBookmarkImport = {},
                    onNavigateToMemoryManagement = {},
                    onNavigateToProviderSettings = {},
                )
            },
            onboardingSpec(),
            playerControlsSpec(isRu, minified),
            playerEpisodesSpec(),
        )
    }

    private fun localizeAnime(
        anime: Anime,
        isRu: Boolean,
        minified: Boolean = false,
    ): Anime {
        if (!minified) {
            return if (isRu) anime else anime.copy(russian = null)
        }
        val (enTitle, ruTitle) =
            when (anime.id) {
                CanonicalAnimeFixtures.HORIMIYA.id -> "Neon Horizon" to "Неоновый горизонт"
                CanonicalAnimeFixtures.NEVERLAND.id -> "Crimson Signal" to "Алый сигнал"
                else -> "Starlight Echo" to "Звёздное эхо"
            }
        return anime.copy(
            name = enTitle,
            russian = if (isRu) ruTitle else null,
        )
    }

    private fun sampleList(
        isRu: Boolean,
        minified: Boolean = false,
    ) =
        persistentListOf(
            localizeAnime(CanonicalAnimeFixtures.HORIMIYA, isRu, minified),
            localizeAnime(CanonicalAnimeFixtures.NEVERLAND, isRu, minified),
            localizeAnime(CanonicalAnimeFixtures.BOCCHI, isRu, minified),
        )

    private fun homeSpec(
        isRu: Boolean,
        minified: Boolean = false,
    ): ScreenshotScreenSpec {
        if (minified) {
            return ScreenshotScreenSpec("home") { MinifiedHomeScreen(isRu = isRu) }
        }
        val heroBocchi =
            localizeAnime(CanonicalAnimeFixtures.BOCCHI, isRu, minified).copy(
                description =
                    when {
                        minified && isRu ->
                            "Демонстрационное описание тайтла для превью интерфейса каталога, карточек и навигации медиаплеера."
                        minified ->
                            "Sample series synopsis used for previewing the catalog layout, artwork cards, and media navigation."
                        isRu ->
                            "Застенчивая и одинокая школьница Хитори Гото мечтает о популярности в рок-группе. " +
                                "Она годами оттачивает игру на гитаре в одиночестве, пока случайная встреча не приводит её в «Жгут»."
                        else ->
                            "Shy and lonely high schooler Hitori Goto dreams of playing in a rock band. " +
                                "After years of practicing guitar alone, a chance encounter pulls her into Kessoku Band."
                    },
                genres =
                    if (isRu) {
                        listOf(
                            Genre(1, "Comedy", "Комедия"),
                            Genre(2, "Music", "Музыка"),
                            Genre(3, "Slice of Life", "Повседневность"),
                        )
                    } else {
                        listOf(
                            Genre(1, "Comedy", null),
                            Genre(2, "Music", null),
                            Genre(3, "Slice of Life", null),
                        )
                    },
            )
        val localizedList = sampleList(isRu, minified)
        val state =
            HomeStore.State(
                heroAnime = heroBocchi,
                trendingAnime = localizedList,
                seasonalAnime = localizedList,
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

    private fun searchSpec(
        isRu: Boolean,
        minified: Boolean = false,
    ): ScreenshotScreenSpec {
        val state =
            SearchStore.State(
                searchResults = sampleList(isRu, minified),
                resolvedPosters = SAMPLE_POSTERS,
                query = if (minified) "Echo" else "Bocchi",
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

    private fun bookmarksSpec(
        isRu: Boolean,
        minified: Boolean = false,
    ): ScreenshotScreenSpec {
        val bookmarks =
            persistentListOf(
                BookmarkItem(anime = localizeAnime(CanonicalAnimeFixtures.HORIMIYA, isRu, minified), status = "watching"),
                BookmarkItem(anime = localizeAnime(CanonicalAnimeFixtures.NEVERLAND, isRu, minified), status = "completed"),
                BookmarkItem(anime = localizeAnime(CanonicalAnimeFixtures.BOCCHI, isRu, minified), status = "planned"),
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

    private fun detailsSpec(
        isRu: Boolean,
        minified: Boolean = false,
    ): ScreenshotScreenSpec {
        if (minified) {
            return ScreenshotScreenSpec("details") { MinifiedDetailsScreen(isRu = isRu) }
        }
        val anime = sampleDetailsAnime(isRu, minified)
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

    private fun sampleDetailsAnime(
        isRu: Boolean,
        minified: Boolean = false,
    ): Anime =
        Anime(
            id = 52991,
            name = if (minified) "Silver Drift" else "Frieren: Beyond Journey's End",
            russian =
                when {
                    !isRu -> null
                    minified -> "Серебряный дрейф"
                    else -> "Провожающая в последний путь Фрирен"
                },
            kind = "tv",
            score = "9.3",
            status = "released",
            episodes = 28,
            episodesAired = 28,
            description =
                when {
                    minified && isRu ->
                        "Пример карточки тайтла со списком эпизодов, метаданными и быстрым переходом к просмотру."
                    minified ->
                        "Sample title details screen showing episode list, metadata tags, and playback actions."
                    isRu ->
                        "После победы над Королём демонов эльфийка-маг Фрирен отправляется в путешествие."
                    else ->
                        "After the defeat of the Demon King, the elven mage Frieren sets out on a quiet journey to understand humanity."
                },
            poster =
                GraphQLPoster(
                    originalUrl = "https://example.com/system/animes/original/52991.jpg",
                    previewUrl = "https://example.com/system/animes/preview/52991.jpg",
                ),
            genres =
                if (isRu) {
                    listOf(Genre(1, "Adventure", "Приключения"), Genre(2, "Drama", "Драма"), Genre(3, "Fantasy", "Фэнтези"))
                } else {
                    listOf(Genre(1, "Adventure", null), Genre(2, "Drama", null), Genre(3, "Fantasy", null))
                },
            studios = listOf(Studio(1, if (minified) "Studio Nova" else "Madhouse")),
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

    private fun playerControlsSpec(
        isRu: Boolean,
        minified: Boolean = false,
    ): ScreenshotScreenSpec {
        if (minified) {
            return ScreenshotScreenSpec("player_controls") { MinifiedPlayerControlsScreen(isRu = isRu) }
        }
        return ScreenshotScreenSpec("player_controls") {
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
                    russianName =
                        when {
                            !isRu -> null
                            minified -> "Серебряный дрейф"
                            else -> "Провожающая в последний путь Фрирен"
                        },
                    animeName = if (minified) "Silver Drift" else "Frieren: Beyond Journey's End",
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
