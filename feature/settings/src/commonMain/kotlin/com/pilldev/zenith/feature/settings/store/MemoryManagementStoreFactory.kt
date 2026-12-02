package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.StorageAnimeItem
import com.pilldev.zenith.domain.model.StorageStats
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.DownloadRepository
import com.pilldev.zenith.domain.repository.StorageManager
import com.pilldev.zenith.provider.model.MediaId
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

class MemoryManagementStoreFactory
    @Inject
    constructor(
        private val storeFactory: StoreFactory,
        private val storageManager: StorageManager,
        private val downloadRepository: DownloadRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        fun create(): MemoryManagementStore =
            object :
                MemoryManagementStore,
                Store<MemoryManagementStore.Intent, MemoryManagementStore.State, MemoryManagementStore.Label> by storeFactory.create(
                    name = "MemoryManagementStore",
                    initialState = MemoryManagementStore.State(),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = ::ExecutorImpl,
                    reducer = ReducerImpl,
                ) {}

        private sealed interface Message {
            data class SetLoading(
                val isLoading: Boolean,
            ) : Message

            data class SetStats(
                val stats: StorageStats,
                val downloadedAnimes: List<StorageAnimeItem>,
            ) : Message

            data class SetError(
                val error: String?,
            ) : Message
        }

        private inner class ExecutorImpl :
            CoroutineExecutor<MemoryManagementStore.Intent, Unit, MemoryManagementStore.State, Message, MemoryManagementStore.Label>(
                mainContext = appDispatchers.main,
            ) {
            override fun executeAction(action: Unit) {
                loadStats()
            }

            override fun executeIntent(intent: MemoryManagementStore.Intent) {
                when (intent) {
                    is MemoryManagementStore.Intent.LoadStats -> loadStats()
                    is MemoryManagementStore.Intent.ClearCoilCache -> clearCoilCache()
                    is MemoryManagementStore.Intent.ClearMetadataCache -> clearMetadataCache()
                    is MemoryManagementStore.Intent.DeleteAnime -> deleteAnime(intent.animeId)
                    is MemoryManagementStore.Intent.DeleteVoiceover ->
                        deleteVoiceover(
                            intent.animeId,
                            intent.voiceoverName,
                            intent.quality,
                        )
                }
            }

            private fun loadStats() {
                dispatch(Message.SetLoading(true))
                scope.launch {
                    try {
                        val stats = withContext(appDispatchers.io) { storageManager.getStorageStats() }
                        val animes = withContext(appDispatchers.io) { storageManager.getDownloadedAnimeItems() }
                        dispatch(Message.SetStats(stats, animes))
                    } catch (e: Exception) {
                        dispatch(Message.SetError(e.localizedMessage))
                    }
                }
            }

            private fun clearCoilCache() {
                scope.launch {
                    try {
                        storageManager.clearCoilCache()
                        publish(MemoryManagementStore.Label.ShowMessage("Кэш изображений очищен"))
                        loadStats()
                    } catch (e: Exception) {
                        dispatch(Message.SetError(e.localizedMessage))
                    }
                }
            }

            private fun clearMetadataCache() {
                scope.launch {
                    try {
                        withContext(appDispatchers.io) { storageManager.clearMetadataCache() }
                        publish(MemoryManagementStore.Label.ShowMessage("Кэш метаданных очищен"))
                        loadStats()
                    } catch (e: Exception) {
                        dispatch(Message.SetError(e.localizedMessage))
                    }
                }
            }

            private fun deleteAnime(animeId: Int) {
                dispatch(Message.SetLoading(true))
                scope.launch {
                    try {
                        withContext(appDispatchers.io) {
                            val mediaId = MediaId(animeId.toString())
                            val downloads = downloadRepository.getDownloadsForAnime(mediaId)
                            downloadRepository.deleteDownloads(
                                mediaId,
                                downloads.map { it.episodeNumber },
                            )
                        }
                        publish(MemoryManagementStore.Label.ShowMessage("Аниме удалено с устройства"))
                        loadStats()
                    } catch (e: Exception) {
                        dispatch(Message.SetError(e.localizedMessage))
                        dispatch(Message.SetLoading(false))
                    }
                }
            }

            private fun deleteVoiceover(
                animeId: Int,
                voiceoverName: String,
                quality: String,
            ) {
                dispatch(Message.SetLoading(true))
                scope.launch {
                    try {
                        withContext(appDispatchers.io) {
                            val mediaId = MediaId(animeId.toString())
                            val downloads = downloadRepository.getDownloadsForAnime(mediaId)
                            val filtered =
                                downloads.filter {
                                    val itemQuality =
                                        if (it.videoUrl.contains(
                                                "?quality=",
                                            )
                                        ) {
                                            it.videoUrl.substringAfter("?quality=")
                                        } else {
                                            ""
                                        }
                                    it.voiceoverName == voiceoverName && itemQuality == quality
                                }
                            downloadRepository.deleteDownloads(
                                mediaId,
                                filtered.map { it.episodeNumber },
                            )
                        }
                        publish(MemoryManagementStore.Label.ShowMessage("Озвучка удалена с устройства"))
                        loadStats()
                    } catch (e: Exception) {
                        dispatch(Message.SetError(e.localizedMessage))
                        dispatch(Message.SetLoading(false))
                    }
                }
            }
        }

        private object ReducerImpl : Reducer<MemoryManagementStore.State, Message> {
            override fun MemoryManagementStore.State.reduce(msg: Message): MemoryManagementStore.State =
                when (msg) {
                    is Message.SetLoading -> copy(isLoading = msg.isLoading)
                    is Message.SetStats ->
                        copy(
                            stats = msg.stats,
                            downloadedAnimes = msg.downloadedAnimes.toImmutableList(),
                            isLoading = false,
                            error = null,
                        )
                    is Message.SetError ->
                        copy(
                            error = msg.error,
                            isLoading = false,
                        )
                }
        }
    }
