package com.pilldev.zenith.data.repository

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.data.model.MangaDto
import com.pilldev.zenith.data.model.toDomain
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.Manga
import com.pilldev.zenith.domain.model.RelatedAnime
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.MangaRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.ProviderResult
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.util.collections.ConcurrentMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import me.tatarka.inject.annotations.Inject

@AppScope
@Inject
public class MangaRepositoryImpl(
    private val httpClient: HttpClient,
    private val appDispatchers: AppDispatchers,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    },
    private val baseUrl: String? = null,
    private val providerRegistry: ProviderRegistry? = null,
    private val playerSettingsManager: PlayerSettingsRepository? = null,
) : MangaRepository {
    private val cache = ConcurrentMap<Int, Manga>()

    override suspend fun getManga(id: Int): Either<DomainError, Manga> =
        withContext(appDispatchers.io) {
            cache[id]?.let { return@withContext it.right() }

            for (provider in resolveOrderedCatalogProviders(providerRegistry, playerSettingsManager)) {
                val result = provider.getManga(id)
                if (result is ProviderResult.Success) {
                    val domain = result.data.toDomain(provider.manifest.id)
                    cache[id] = domain
                    return@withContext domain.right()
                }
            }

            val endpointBase = baseUrl?.trimEnd('/') ?: return@withContext DomainError
                .NotFound(
                    message = "No metadata catalog configured for manga $id",
                ).left()

            try {
                val mangaElement =
                    withTimeout(12_000L) {
                        httpClient.get("$endpointBase/api/mangas/$id").body<JsonElement>()
                    }
                val dto = json.decodeFromJsonElement<MangaDto>(mangaElement)

                val relatedAnime = runCatching {
                    val relatedElement =
                        withTimeout(12_000L) {
                            httpClient.get("$endpointBase/api/mangas/$id/related").body<JsonElement>()
                        }
                    val relatedList = json.decodeFromJsonElement<List<RelatedAnime>>(relatedElement)
                    relatedList.filter { it.anime != null }.toImmutableList()
                }.getOrDefault(emptyList<RelatedAnime>().toImmutableList())

                val domain = dto.toDomain(relatedAnime)
                cache[id] = domain
                domain.right()
            } catch (e: Throwable) {
                if (e is CancellationException && e !is TimeoutCancellationException) throw e
                DomainError.Network(message = e.message ?: "Failed to fetch manga $id", cause = e).left()
            }
        }
}
