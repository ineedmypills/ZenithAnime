package com.pilldev.zenith.feature.search.store

import com.pilldev.zenith.domain.repository.AnimeRepository
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

class SearchPopularLoader
    @Inject
    constructor(
        private val repository: AnimeRepository,
        private val appDispatchers: AppDispatchers,
    ) {
        fun prefetchPopular(scope: CoroutineScope) {
            scope.launch {
                try {
                    val popular = withContext(appDispatchers.io) { repository.getPopularCache() }
                    if (popular.isNullOrEmpty()) {
                        val results =
                            withContext(appDispatchers.io) {
                                repository.searchAnimes(
                                    query = "",
                                    limit = 50,
                                    page = 1,
                                    order = "popularity",
                                )
                            }
                        if (results.isNotEmpty()) {
                            withContext(appDispatchers.io) {
                                repository.setPopularCache(results)
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Suppress background errors
                }
            }
        }
    }
