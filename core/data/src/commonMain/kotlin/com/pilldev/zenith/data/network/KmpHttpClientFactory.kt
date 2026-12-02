package com.pilldev.zenith.data.network

import com.pilldev.zenith.data.PlayerSettingsManager
import io.ktor.client.HttpClient
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

public fun createKmpHttpClient(
    json: Json,
    baseUrl: String,
    playerSettingsManager: PlayerSettingsManager,
): HttpClient {
    val client =
        HttpClient(io.ktor.client.engine.okhttp.OkHttp) {
            install(io.ktor.client.plugins.cookies.HttpCookies) {
                storage = io.ktor.client.plugins.cookies
                    .AcceptAllCookiesStorage()
            }

            install(NetworkTrafficInspectorPlugin)

            install(DefaultRequest) {
                url(baseUrl)
                headers.set(HttpHeaders.UserAgent, playerSettingsManager.userAgent.value)
            }

            install(io.ktor.client.plugins.HttpTimeout) {
                requestTimeoutMillis = 15000L
                connectTimeoutMillis = 6000L
                socketTimeoutMillis = 10000L
            }

            install(HttpRequestRetry) {
                maxRetries = 3
                retryIf { _, response ->
                    response.status == HttpStatusCode.InternalServerError ||
                        response.status == HttpStatusCode.GatewayTimeout ||
                        response.status == HttpStatusCode.ServiceUnavailable ||
                        response.status == HttpStatusCode.TooManyRequests
                }
                delayMillis { retry -> (1500L * (1 shl (retry - 1))).coerceAtMost(10000L) }
            }

            install(io.ktor.client.plugins.compression.ContentEncoding) {
                gzip()
                deflate()
            }
            install(ContentNegotiation) {
                json(json)
            }
        }

    return client
}
