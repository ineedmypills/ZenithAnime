package com.pilldev.zenith.feature.details.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.pilldev.zenith.domain.model.DownloadItem
import com.pilldev.zenith.domain.model.DubbingStudio
import com.pilldev.zenith.domain.model.SourceFetchResult
import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.DownloadRepository
import com.pilldev.zenith.domain.usecase.player.GroupSourcesUseCase
import com.pilldev.zenith.feature.details.store.DetailsStore
import com.pilldev.zenith.feature.details.store.DetailsStoreFactory
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.ui.decompose.asValue
import com.pilldev.zenith.ui.di.ComponentDeps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

/**
 * Interface representing the details screen component.
 */
public interface DetailsComponent {
    /** The state model value. */
    public val models: Value<DetailsStore.State>

    /** Decompose slot for download manager sheet. */
    public val downloadManagerSlot: Value<ChildSlot<*, DownloadManagerChild>>

    /** Decompose slot for feedback prompt sheet. */
    public val feedbackSlot: Value<ChildSlot<*, FeedbackChild>>

    /** Store labels side effects flow. */
    public val labels: Flow<DetailsStore.Label>

    /** Continuous stream of download items. */
    public val downloads: Flow<List<DownloadItem>>

    /** Loads streaming sources for an anime. */
    public suspend fun getSources(
        animeId: Int,
        animeName: String,
        russianName: String?,
    ): SourceFetchResult

    /** Resolves balanced dubbing studio metadata for raw translation names. */
    public suspend fun resolveBalancedStudios(
        translationNames: List<String>,
    ): Map<String, List<DubbingStudio>> = emptyMap()

    /** Schedules a new episode download. */
    public fun addDownload(
        animeId: Int,
        episodeNumber: Int,
        animeName: String,
        russianName: String?,
        voiceoverName: String,
        sourceType: String,
        videoUrl: String,
    )

    /** Deletes an episode download. */
    public fun deleteDownload(
        seasonId: Int,
        episodeNumber: Int,
    )

    /** Open download manager sheet. */
    public fun onOpenDownloadManager()

    /** Dismiss download manager sheet. */
    public fun onDismissDownloadManager()

    /** Open feedback prompt sheet. */
    public fun onOpenFeedback()

    /** Dismiss feedback prompt sheet. */
    public fun onDismissFeedback()

    /** Accepts user intent to store. */
    public fun onIntent(intent: DetailsStore.Intent)

    /** Resolves cached ARGB color value for a poster if available. */
    public fun getCachedColorArgb(posterUrl: String?): Long? = null

    public sealed interface DownloadManagerChild {
        public data object DownloadManager : DownloadManagerChild
    }

    public sealed interface FeedbackChild {
        public data object Feedback : FeedbackChild
    }
}

@Serializable
private data object DownloadManagerConfig

@Serializable
private data object FeedbackConfig

/**
 * Default implementation of [DetailsComponent].
 */
public class DefaultDetailsComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        private val storeFactory: DetailsStoreFactory,
        private val downloadRepository: DownloadRepository,
        private val animeRepository: AnimeRepository,
        private val deps: ComponentDeps,
        private val groupSourcesUseCase: GroupSourcesUseCase,
    ) : DetailsComponent,
        ComponentContext by componentContext {
        public constructor(
            componentContext: ComponentContext,
            storeFactory: DetailsStoreFactory,
            downloadRepository: DownloadRepository,
            animeRepository: AnimeRepository,
            deps: ComponentDeps,
        ) : this(
            componentContext = componentContext,
            storeFactory = storeFactory,
            downloadRepository = downloadRepository,
            animeRepository = animeRepository,
            deps = deps,
            groupSourcesUseCase = GroupSourcesUseCase(deps.playerSettingsRepository, deps.appDispatchers),
        )

        private val store = instanceKeeper.getStore { storeFactory.create() }
        private val downloadManagerNavigation = SlotNavigation<DownloadManagerConfig>()
        private val feedbackNavigation = SlotNavigation<FeedbackConfig>()
        private val coroutineScope = CoroutineScope(deps.appDispatchers.main + SupervisorJob())

        init {
            lifecycle.doOnDestroy { coroutineScope.cancel() }
        }

        public override fun getCachedColorArgb(posterUrl: String?): Long? {
            if (posterUrl.isNullOrBlank()) return null
            return storeFactory.paletteCache
                .getColor(posterUrl)
                ?.value
                ?.toLong()
        }

        override val labels: Flow<DetailsStore.Label> = store.labels

        override val models: Value<DetailsStore.State> = asValue(store, deps.appDispatchers.main)

        override val downloads: Flow<List<DownloadItem>> = downloadRepository.getDownloadsFlow()

        override suspend fun getSources(
            animeId: Int,
            animeName: String,
            russianName: String?,
        ): SourceFetchResult =
            withContext(deps.appDispatchers.io) {
                animeRepository.getSources(animeId, animeName, russianName)
            }

        override suspend fun resolveBalancedStudios(
            translationNames: List<String>,
        ): Map<String, List<DubbingStudio>> =
            withContext(deps.appDispatchers.default) {
                groupSourcesUseCase.resolveBalancedStudios(translationNames)
            }

        override fun addDownload(
            animeId: Int,
            episodeNumber: Int,
            animeName: String,
            russianName: String?,
            voiceoverName: String,
            sourceType: String,
            videoUrl: String,
        ) {
            coroutineScope.launch(deps.appDispatchers.io) {
                downloadRepository.addDownload(
                    mediaId = MediaId(animeId.toString()),
                    episodeNumber = episodeNumber,
                    animeName = animeName,
                    russianName = russianName,
                    voiceoverName = voiceoverName,
                    sourceType = sourceType,
                    videoUrl = videoUrl,
                )
            }
        }

        override fun deleteDownload(
            seasonId: Int,
            episodeNumber: Int,
        ) {
            coroutineScope.launch(deps.appDispatchers.io) {
                downloadRepository.deleteDownload(MediaId(seasonId.toString()), episodeNumber)
            }
        }

        override val downloadManagerSlot: Value<ChildSlot<*, DetailsComponent.DownloadManagerChild>> =
            childSlot(
                source = downloadManagerNavigation,
                serializer = DownloadManagerConfig.serializer(),
                handleBackButton = true,
                key = "DownloadManagerSlot",
            ) { _, _ -> DetailsComponent.DownloadManagerChild.DownloadManager }

        override val feedbackSlot: Value<ChildSlot<*, DetailsComponent.FeedbackChild>> =
            childSlot(
                source = feedbackNavigation,
                serializer = FeedbackConfig.serializer(),
                handleBackButton = true,
                key = "FeedbackSlot",
            ) { _, _ -> DetailsComponent.FeedbackChild.Feedback }

        override fun onOpenDownloadManager() {
            downloadManagerNavigation.activate(DownloadManagerConfig)
        }

        override fun onDismissDownloadManager() {
            downloadManagerNavigation.dismiss()
        }

        override fun onOpenFeedback() {
            feedbackNavigation.activate(FeedbackConfig)
        }

        override fun onDismissFeedback() {
            feedbackNavigation.dismiss()
        }

        public override fun onIntent(intent: DetailsStore.Intent) {
            store.accept(intent)
        }
    }
