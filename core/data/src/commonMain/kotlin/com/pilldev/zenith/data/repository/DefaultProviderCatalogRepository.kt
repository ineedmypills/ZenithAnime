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
            val cleanUrl = indexUrl.trim()
            val primaryResult = fetchCatalogOnce(cleanUrl)
            if (primaryResult is Either.Right) {
                return@withContext primaryResult
            }

            val fallbackUrl = deriveFallbackIndexUrl(cleanUrl) ?: return@withContext primaryResult
            logger.d { "Falling back to catalog index URL: $fallbackUrl (from $cleanUrl)" }
            fetchCatalogOnce(fallbackUrl)
        }

    private suspend fun fetchCatalogOnce(targetUrl: String): Either<DomainError, ProviderCatalogIndex> =
        try {
            val response = httpClient.get(targetUrl)
            if (!response.status.isSuccess()) {
                val msg = "Failed to fetch provider catalog from $targetUrl: HTTP ${response.status.value}"
                logger.w { msg }
                DomainError.Network(msg).left()
            } else {
                val body = response.bodyAsText()
                val catalog = json.decodeFromString(ProviderCatalogIndex.serializer(), body)
                val resolvedProviders = catalog.providers.map { entry ->
                    entry.copy(
                        icon = appendVersionQuery(resolveUrl(targetUrl, entry.icon), entry.version),
                        artifact = entry.artifact?.let { art ->
                            art.copy(url = resolveUrl(targetUrl, art.url) ?: art.url)
                        },
                        androidArtifact = entry.androidArtifact?.let { art ->
                            art.copy(url = resolveUrl(targetUrl, art.url) ?: art.url)
                        },
                        desktopArtifact = entry.desktopArtifact?.let { art ->
                            art.copy(url = resolveUrl(targetUrl, art.url) ?: art.url)
                        },
                    )
                }
                val normalizedCatalog = catalog.copy(
                    icon = resolveUrl(targetUrl, catalog.icon),
                    providers = resolvedProviders,
                )
                normalizedCatalog.right()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logger.e(e) { "Error fetching catalog from $targetUrl" }
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e::class.simpleName ?: "Network error"
            DomainError.Network("Error fetching catalog: $detail", e).left()
        }

    private fun deriveFallbackIndexUrl(url: String): String? {
        val withoutFragment = url.substringBefore('#').trim()
        if (withoutFragment.isBlank()) return null

        val queryIdx = withoutFragment.indexOf('?')
        val pathPart = if (queryIdx >= 0) withoutFragment.substring(0, queryIdx) else withoutFragment
        val queryPart = if (queryIdx >= 0) withoutFragment.substring(queryIdx) else ""

        if (pathPart.endsWith(".json", ignoreCase = true)) return null

        val normalizedPath = when {
            pathPart.endsWith("/index.html", ignoreCase = true) ->
                pathPart.dropLast("/index.html".length) + "/index.json"
            else ->
                "${pathPart.trimEnd('/')}/index.json"
        }

        val candidate = normalizedPath + queryPart
        return candidate.takeIf { it != url }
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
