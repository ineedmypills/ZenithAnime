package com.pilldev.zenith.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.AnimeCacheEntity
import com.pilldev.zenith.data.local.AnimeFtsEntity
import com.pilldev.zenith.data.local.dao.ZenithAnimeCacheDao
import com.pilldev.zenith.data.local.dao.ZenithAnimeFtsDao
import com.pilldev.zenith.data.repository.toAnime
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.model.ProviderResult
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock

@OptIn(ExperimentalPagingApi::class)
public class AnimeRemoteMediator(
    private val query: String,
    private val categoryType: String,
    private val catalogProvider: CatalogProvider,
    private val animeCacheDao: ZenithAnimeCacheDao,
    private val animeFtsDao: ZenithAnimeFtsDao,
    private val json: Json,
) : RemoteMediator<Int, AnimeCacheEntity>() {
    private val logger = Logger.withTag("AnimeRemoteMediator")

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, AnimeCacheEntity>,
    ): MediatorResult {
        return try {
            val page = when (loadType) {
                LoadType.REFRESH -> 1
                LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
                LoadType.APPEND -> {
                    val lastItem = state.lastItemOrNull()
                    if (lastItem == null) {
                        1
                    } else {
                        (state.pages.sumOf { it.data.size } / state.config.pageSize) + 1
                    }
                }
            }

            val pageSize = state.config.pageSize
            val providerResult = catalogProvider.search(query = query, page = page, pageSize = pageSize)

            when (providerResult) {
                is ProviderResult.Success -> {
                    val items = providerResult.data.items
                    val now = Clock.System.now().toEpochMilliseconds()
                    val animeEntities = items.map { item ->
                        val anime = item.toAnime()
                        AnimeCacheEntity(
                            mediaId = anime.mediaId.value,
                            json = json.encodeToString(anime),
                            type = categoryType,
                            query = query,
                            timestamp = now,
                        )
                    }
                    val ftsEntities = items.map { item ->
                        val anime = item.toAnime()
                        AnimeFtsEntity(
                            rowId = 0,
                            mediaId = anime.mediaId.value,
                            russian = anime.russian.orEmpty(),
                            english = anime.name,
                            romaji = "",
                            synonyms = anime.mediaRef.alternateTitles.joinToString(" "),
                            synopsis = anime.description.orEmpty(),
                        )
                    }

                    if (loadType == LoadType.REFRESH) {
                        animeCacheDao.clearAnimeCacheByType(categoryType)
                    }

                    if (animeEntities.isNotEmpty()) {
                        animeCacheDao.insertAnimeCache(animeEntities)
                        animeFtsDao.insertAll(ftsEntities)
                    }

                    val endOfPaginationReached = !providerResult.data.hasNextPage || items.isEmpty()
                    MediatorResult.Success(endOfPaginationReached = endOfPaginationReached)
                }
                is ProviderResult.Failure -> {
                    logger.w { "Failed to load remote anime for query '$query': ${providerResult.message}" }
                    MediatorResult.Error(Exception(providerResult.message))
                }
            }
        } catch (e: Exception) {
            logger.e(e) { "Error in AnimeRemoteMediator for query '$query'" }
            MediatorResult.Error(e)
        }
    }
}
