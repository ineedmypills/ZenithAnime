package com.pilldev.zenith.data.repository

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.data.model.CharacterDto
import com.pilldev.zenith.data.model.toDomain
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.Character
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.CharacterRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.util.collections.ConcurrentMap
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
public class CharacterRepositoryImpl(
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
) : CharacterRepository {
    private val cache = ConcurrentMap<Int, Character>()

    override suspend fun getCharacter(id: Int): Either<DomainError, Character> =
        withContext(appDispatchers.io) {
            cache[id]?.let { return@withContext it.right() }

            val providerCharacter = queryCatalogProviders(providerRegistry, playerSettingsManager) {
                it.getCharacter(id)
            }?.toDomain()
            if (providerCharacter != null) {
                cache[id] = providerCharacter
                return@withContext providerCharacter.right()
            }

            val endpointBase = baseUrl?.trimEnd('/') ?: return@withContext DomainError
                .NotFound(
                    message = "No metadata catalog configured for character $id",
                ).left()

            try {
                val jsonElement =
                    withTimeout(12_000L) {
                        httpClient.get("$endpointBase/api/characters/$id").body<JsonElement>()
                    }
                val dto = json.decodeFromJsonElement<CharacterDto>(jsonElement)
                val domain = dto.toDomain()
                cache[id] = domain
                domain.right()
            } catch (e: Throwable) {
                if (e is CancellationException && e !is TimeoutCancellationException) throw e
                DomainError.Network(message = e.message ?: "Failed to fetch character $id", cause = e).left()
            }
        }
}
