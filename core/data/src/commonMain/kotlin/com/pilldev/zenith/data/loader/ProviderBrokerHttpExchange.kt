package com.pilldev.zenith.data.loader

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.network.HostAllowListMatcher
import com.pilldev.zenith.provider.ipc.PROVIDER_WORKER_MAX_HTTP_BODY_BYTES
import com.pilldev.zenith.provider.ipc.ProviderBrokerOperation
import com.pilldev.zenith.provider.ipc.ProviderBrokerResult
import com.pilldev.zenith.provider.ipc.ProviderWorkerBrokerResponse
import com.pilldev.zenith.provider.ipc.ProviderWorkerFailureCode
import com.pilldev.zenith.provider.model.PluginManifest
import io.ktor.client.HttpClient
import io.ktor.client.request.headers
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.takeFrom
import io.ktor.utils.io.cancel
import io.ktor.utils.io.readTo
import kotlinx.io.Buffer
import kotlinx.io.readByteArray

internal class ProviderBrokerHttpExchange(
    private val client: HttpClient,
    private val manifest: PluginManifest,
) {
    private val logger = Logger.withTag("ProviderBrokerHttpExchange")

    suspend fun handle(
        operation: ProviderBrokerOperation.HttpRequest,
        requestBody: ByteArray?,
    ): ProviderWorkerBrokerResponse {
        val declaredBody = operation.body
        require(
            if (declaredBody == null) {
                requestBody == null
            } else {
                requestBody != null && declaredBody.sizeBytes == requestBody.size.toLong()
            },
        ) {
            "Provider HTTP request body does not match its declared blob"
        }
        require(requestBody == null || requestBody.size <= PROVIDER_WORKER_MAX_HTTP_BODY_BYTES) {
            "Provider HTTP request body exceeds the size limit"
        }
        val method = HttpMethod.parse(operation.method.uppercase())
        require(method in ALLOWED_METHODS) { "Provider HTTP method is not allowed" }
        require(requestBody == null || method !in BODYLESS_METHODS) {
            "Provider HTTP method cannot include a request body"
        }
        validateHeaders(operation.headers)

        var currentUrl = validateUrl(operation.url)
        var currentHeaders = operation.headers
        var currentMethod = method
        var currentBody = requestBody
        logger.d { "[${manifest.id.value}] HTTP ${currentMethod.value} $currentUrl (bodyBytes=${currentBody?.size})" }
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            val response = client.request(currentUrl) {
                this.method = currentMethod
                headers {
                    currentHeaders.forEach { (name, values) ->
                        if (name.lowercase() !in REQUEST_HOP_BY_HOP_HEADERS) {
                            values.forEach { append(name, it) }
                        }
                    }
                }
                if (currentBody != null) setBody(currentBody)
            }
            val location = response.headers[HttpHeaders.Location]
            if (response.status.value !in REDIRECT_STATUS_CODES || location == null) {
                logger.d { "[${manifest.id.value}] HTTP response ${response.status.value} for $currentUrl" }
                return response.toBrokerResponse()
            }

            logger.d { "[${manifest.id.value}] HTTP redirect (${response.status.value}) to $location" }
            response.bodyAsChannel().cancel()
            require(redirectCount < MAX_REDIRECTS) { "Provider HTTP redirect limit exceeded" }
            require(location.length <= MAX_URL_LENGTH) { "Provider redirect URL exceeds the size limit" }
            val nextUrl = resolveRedirect(currentUrl, location)
            if (!sameOrigin(currentUrl, nextUrl)) {
                currentHeaders = currentHeaders.filterKeys { it.lowercase() !in SENSITIVE_HEADERS }
            }
            if (response.status.value == 303 ||
                (response.status.value in setOf(301, 302) && currentMethod == HttpMethod.Post)
            ) {
                currentMethod = HttpMethod.Get
                currentBody = null
                currentHeaders = currentHeaders.filterKeys { it.lowercase() != HttpHeaders.ContentType.lowercase() }
            }
            currentUrl = validateUrl(nextUrl)
        }
        return failed(ProviderWorkerFailureCode.BROKER_FAILURE, "Provider HTTP redirect limit exceeded")
    }

    fun validateUrl(value: String): String {
        require(value.length <= MAX_URL_LENGTH) { "Provider URL exceeds the size limit" }
        val url = Url(value)
        require(url.protocol.name == "http" || url.protocol.name == "https") {
            "Provider broker only permits HTTP and HTTPS URLs"
        }
        require(url.user == null && url.password == null) { "Provider URL cannot include credentials" }
        if (!HostAllowListMatcher.isHostAllowed(url.host, manifest.hosts)) {
            logger.w { "[${manifest.id.value}] Blocked request to undeclared host: '${url.host}' (allowed: ${manifest.hosts})" }
            throw IllegalArgumentException("Provider URL host is not declared in the package manifest: ${url.host}")
        }
        return url.toString()
    }

    private suspend fun HttpResponse.toBrokerResponse(): ProviderWorkerBrokerResponse {
        val declaredSize = headers[HttpHeaders.ContentLength]?.toLongOrNull()
        if (declaredSize != null && declaredSize > PROVIDER_WORKER_MAX_HTTP_BODY_BYTES) {
            bodyAsChannel().cancel()
            throw IllegalArgumentException("Provider HTTP response body exceeds the size limit")
        }
        val channel = bodyAsChannel()
        val output = Buffer()
        var receivedBytes = 0L
        try {
            while (!channel.isClosedForRead) {
                val remainingCapacity = MAX_HTTP_BODY_BYTES - receivedBytes + 1
                val toRead = minOf(READ_BUFFER_BYTES.toLong(), remainingCapacity)
                val readCount = channel.readTo(output, toRead)
                if (readCount <= 0L) break
                receivedBytes += readCount
                require(receivedBytes <= MAX_HTTP_BODY_BYTES) {
                    "Provider HTTP response body exceeds the size limit"
                }
            }
        } catch (e: Throwable) {
            channel.cancel(e)
            throw e
        }
        return ProviderWorkerBrokerResponse(
            result = ProviderBrokerResult.HttpResponse(
                statusCode = status.value,
                headers = boundedResponseHeaders(),
            ),
            responseBody = output.readByteArray(),
        )
    }

    private fun HttpResponse.boundedResponseHeaders(): Map<String, List<String>> {
        val result = linkedMapOf<String, List<String>>()
        var totalBytes = 0
        headers.entries().forEach { entry ->
            if (entry.key.lowercase() in RESPONSE_HOP_BY_HOP_HEADERS) return@forEach
            require(result.size < MAX_RESPONSE_HEADER_COUNT) { "Provider HTTP response has too many headers" }
            val values = entry.value
            require(values.size <= MAX_RESPONSE_HEADER_VALUES) { "Provider HTTP response header has too many values" }
            totalBytes += entry.key.length + values.sumOf(String::length)
            require(totalBytes <= MAX_RESPONSE_HEADER_BYTES) { "Provider HTTP response headers exceed the size limit" }
            result[entry.key] = values
        }
        return result
    }

    private fun resolveRedirect(
        from: String,
        location: String,
    ): String {
        val trimmed = location.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return Url(trimmed).toString()
        }
        return URLBuilder(Url(from))
            .apply {
                encodedParameters.clear()
                fragment = ""
                takeFrom(trimmed)
            }.build()
            .toString()
    }

    private fun sameOrigin(
        first: String,
        second: String,
    ): Boolean {
        val left = Url(first)
        val right = Url(second)
        return left.protocol == right.protocol &&
            left.host.equals(right.host, ignoreCase = true) &&
            left.port == right.port
    }

    private fun validateHeaders(headers: Map<String, List<String>>) {
        require(headers.size <= MAX_REQUEST_HEADER_COUNT) { "Provider HTTP request has too many headers" }
        var totalBytes = 0
        headers.forEach { (name, values) ->
            require(name.length in 1..MAX_HEADER_NAME_LENGTH) { "Provider HTTP header name is invalid" }
            require(values.size <= MAX_REQUEST_HEADER_VALUES) { "Provider HTTP header has too many values" }
            require(name.none { it.code < 0x20 || it.code == 0x7f }) { "Provider HTTP header name is invalid" }
            values.forEach { value ->
                require(value.length <= MAX_HEADER_VALUE_LENGTH && value.none { it == '\r' || it == '\n' }) {
                    "Provider HTTP header value is invalid"
                }
                totalBytes += name.length + value.length
            }
        }
        require(totalBytes <= MAX_REQUEST_HEADER_BYTES) { "Provider HTTP request headers exceed the size limit" }
    }

    private fun failed(
        code: ProviderWorkerFailureCode,
        message: String,
    ): ProviderWorkerBrokerResponse {
        logger.w { "[${manifest.id.value}] HTTP exchange failed ($code): $message" }
        return ProviderWorkerBrokerResponse(ProviderBrokerResult.Failed(code, message.take(MAX_ERROR_MESSAGE_LENGTH)))
    }

    private companion object {
        const val MAX_REDIRECTS = 8
        const val MAX_URL_LENGTH = 4_096
        const val MAX_ERROR_MESSAGE_LENGTH = 1_024
        const val MAX_HTTP_BODY_BYTES = PROVIDER_WORKER_MAX_HTTP_BODY_BYTES.toLong()
        const val READ_BUFFER_BYTES = 16 * 1024
        const val MAX_REQUEST_HEADER_COUNT = 64
        const val MAX_REQUEST_HEADER_VALUES = 16
        const val MAX_REQUEST_HEADER_BYTES = 32 * 1024
        const val MAX_HEADER_NAME_LENGTH = 128
        const val MAX_HEADER_VALUE_LENGTH = 8 * 1024
        const val MAX_RESPONSE_HEADER_COUNT = 64
        const val MAX_RESPONSE_HEADER_VALUES = 16
        const val MAX_RESPONSE_HEADER_BYTES = 32 * 1024
        val ALLOWED_METHODS = setOf(
            HttpMethod.Get,
            HttpMethod.Head,
            HttpMethod.Post,
            HttpMethod.Put,
            HttpMethod.Patch,
            HttpMethod.Delete,
            HttpMethod.Options,
        )
        val BODYLESS_METHODS = setOf(HttpMethod.Get, HttpMethod.Head)
        val REDIRECT_STATUS_CODES = setOf(301, 302, 303, 307, 308)
        val SENSITIVE_HEADERS = setOf(
            HttpHeaders.Authorization.lowercase(),
            HttpHeaders.Cookie.lowercase(),
            HttpHeaders.ProxyAuthorization.lowercase(),
        )
        val REQUEST_HOP_BY_HOP_HEADERS = setOf(
            HttpHeaders.Connection.lowercase(),
            HttpHeaders.ContentLength.lowercase(),
            HttpHeaders.Host.lowercase(),
            HttpHeaders.ProxyAuthorization.lowercase(),
            HttpHeaders.TransferEncoding.lowercase(),
        )
        val RESPONSE_HOP_BY_HOP_HEADERS = setOf(
            HttpHeaders.Connection.lowercase(),
            "keep-alive",
            HttpHeaders.ProxyAuthenticate.lowercase(),
            HttpHeaders.ProxyAuthorization.lowercase(),
            HttpHeaders.TE.lowercase(),
            "trailer",
            HttpHeaders.TransferEncoding.lowercase(),
            HttpHeaders.Upgrade.lowercase(),
        )
    }
}
