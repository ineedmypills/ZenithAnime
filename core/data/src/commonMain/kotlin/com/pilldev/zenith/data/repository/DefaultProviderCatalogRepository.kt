package com.pilldev.zenith.data.repository

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderCatalogIndex
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.ProviderCatalogRepository
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import me.tatarka.inject.annotations.Inject

@Inject
public class DefaultProviderCatalogRepository(
    private val httpClient: HttpClient,
    private val appDispatchers: AppDispatchers,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) : ProviderCatalogRepository {
    private val logger = Logger.withTag("ProviderCatalogRepository")

    override suspend fun fetchCatalog(indexUrl: String): Either<DomainError, ProviderCatalogIndex> =
        withContext(appDispatchers.io) {
            try {
                val response = httpClient.get(indexUrl)
                if (!response.status.isSuccess()) {
                    val msg = "Failed to fetch provider catalog from $indexUrl: HTTP ${response.status.value}"
                    logger.w { msg }
                    return@withContext DomainError.Network(msg).left()
                }

                val body = response.bodyAsText()
                val catalog = json.decodeFromString(ProviderCatalogIndex.serializer(), body)
                val resolvedProviders = catalog.providers.map { entry ->
                    entry.copy(
                        icon = appendVersionQuery(resolveUrl(indexUrl, entry.icon), entry.version),
                        artifact = entry.artifact?.let { art ->
                            art.copy(url = resolveUrl(indexUrl, art.url) ?: art.url)
                        },
                        androidArtifact = entry.androidArtifact?.let { art ->
                            art.copy(url = resolveUrl(indexUrl, art.url) ?: art.url)
                        },
                        desktopArtifact = entry.desktopArtifact?.let { art ->
                            art.copy(url = resolveUrl(indexUrl, art.url) ?: art.url)
                        },
                    )
                }
                val normalizedCatalog = catalog.copy(
                    icon = resolveUrl(indexUrl, catalog.icon),
                    providers = resolvedProviders,
                )
                normalizedCatalog.right()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                logger.e(e) { "Error fetching catalog from $indexUrl" }
                val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName ?: "Network error"
                DomainError.Network("Error fetching catalog: $detail", e).left()
            }
        }

    private fun resolveUrl(
        baseUrl: String,
        relativeOrAbsolute: String?
    ): String? {
        if (relativeOrAbsolute.isNullOrBlank()) return null
        if (relativeOrAbsolute.startsWith("http://") || relativeOrAbsolute.startsWith("https://")) {
            return relativeOrAbsolute
        }
        val base = baseUrl.substringBeforeLast('/')
        return "$base/${relativeOrAbsolute.removePrefix("/")}"
    }

    private fun appendVersionQuery(
        url: String?,
        version: String,
    ): String? {
        if (url.isNullOrBlank() || version.isBlank()) return url
        if (!url.startsWith("http://") && !url.startsWith("https://")) return url
        if (url.contains("?v=") || url.contains("&v=")) return url
        val separator = if (url.contains('?')) '&' else '?'
        return "$url${separator}v=$version"
    }
}
