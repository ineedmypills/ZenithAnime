package com.pilldev.zenith.domain.usecase.anime

import com.pilldev.zenith.domain.model.Anime
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.repository.AnimeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import me.tatarka.inject.annotations.Inject

public sealed class FullDetailsResult {
    public data class Details(
        val anime: Anime,
    ) : FullDetailsResult()

    public data class MainPoster(
        val url: String?,
        val provider: String? = null,
    ) : FullDetailsResult()

    public data class Related(
        val items: List<RelatedAnime>,
    ) : FullDetailsResult()

    public data class RelatedPosters(
        val posters: Map<Int, String>,
    ) : FullDetailsResult()

    public data class Error(
        val message: String,
    ) : FullDetailsResult()
}

@Inject
public open class GetAnimeFullDetailsUseCase(
    private val repository: AnimeRepository,
    private val appDispatchers: com.pilldev.zenith.domain.repository.AppDispatchers,
) {
    public open operator fun invoke(
        animeId: Int,
        posterChain: List<String>,
    ): Flow<FullDetailsResult> =
        flow {
            val details = repository.getAnimeDetails(animeId)
            emit(FullDetailsResult.Details(details))

            val mainPoster = repository.resolvePosterWithProvider(details, posterChain)
            emit(FullDetailsResult.MainPoster(mainPoster?.url, mainPoster?.provider))

            try {
                val related = repository.getRelatedAnimes(animeId)
                emit(FullDetailsResult.Related(related))

                val relatedPosters = mutableMapOf<Int, String>()
                related.forEach { r ->
                    r.anime?.let { ra ->
                        repository.resolvePoster(ra, posterChain)?.let { rp ->
                            relatedPosters[ra.id] = rp
                            emit(FullDetailsResult.RelatedPosters(relatedPosters.toMap()))
                        }
                    }
                }
            } catch (e: Exception) {
                co.touchlab.kermit.Logger
                    .withTag("GetAnimeFullDetailsUseCase")
                    .w(e) { "Failed to load related anime for id=$animeId: ${e.message}" }
            }
        }.catch { e ->
            emit(FullDetailsResult.Error(e.localizedMessage ?: "Unknown error"))
        }.flowOn(appDispatchers.io)

    public open operator fun invoke(
        animeId: Int,
        posterProvider: String,
    ): Flow<FullDetailsResult> = invoke(animeId, listOf(posterProvider))
}
