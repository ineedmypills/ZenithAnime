package com.pilldev.zenith.data.network

import arrow.resilience.Schedule
import co.touchlab.kermit.Logger
import com.pilldev.zenith.provider.model.ProviderId
import io.ktor.client.call.HttpClientCall
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.takeFrom
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableJob
import okio.IOException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

public open class ProviderNetworkException(
    public val providerId: ProviderId,
    public val host: String,
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

public class RateLimitExceededException(
    providerId: ProviderId,
    host: String,
    public val retryAfterMs: Long?,
    message: String = "Provider '${providerId.value}' rate-limited by host '$host' (retry-after: ${retryAfterMs ?: "unknown"}ms)",
) : ProviderNetworkException(providerId, host, message)

public class AntiBotChallengeException(
    providerId: ProviderId,
    host: String,
    public val details: String = "Anti-bot challenge (Cloudflare/DDoS-Guard) detected",
    message: String = "Provider '${providerId.value}' encountered anti-bot challenge at host '$host': $details",
) : ProviderNetworkException(providerId, host, message)

public class ProviderResilienceConfig {
    public var providerId: ProviderId = ProviderId("unknown")
    public var maxRetries: Int = 3
    public var baseDelayMs: Long = 1000L
    public var maxDelayMs: Long = 10000L
    public var jitter: Boolean = true
    public var delay: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) }
    public var clock: Clock = Clock.System
    public var onRetry: ((attempt: Int, delayMs: Long, reason: String) -> Unit)? = null
}

public val ProviderResiliencePlugin: ClientPlugin<ProviderResilienceConfig> =
    createClientPlugin("ProviderResiliencePlugin", ::ProviderResilienceConfig) {
        val providerId = pluginConfig.providerId
        val maxRetries = pluginConfig.maxRetries
        val baseDelayMs = pluginConfig.baseDelayMs
        val maxDelayMs = pluginConfig.maxDelayMs
        val jitter = pluginConfig.jitter
        val delayFn = pluginConfig.delay
        val clock = pluginConfig.clock
        val onRetry = pluginConfig.onRetry

        on(Send) { request ->
            var attempt = 0
            val host = request.url.host
            val schedule = ProviderResilienceSchedule.create(
                maxRetries = maxRetries,
                baseDelay = baseDelayMs.milliseconds,
                maxDelay = maxDelayMs.milliseconds,
                jitter = jitter,
            )
            var scheduleStep = schedule.step
            lateinit var finalCall: HttpClientCall

            while (true) {
                val subRequest = HttpRequestBuilder().takeFrom(request)
                request.executionContext.invokeOnCompletion { cause ->
                    val subRequestJob = subRequest.executionContext as? CompletableJob
                    if (cause == null) {
                        subRequestJob?.complete()
                    } else {
                        subRequestJob?.completeExceptionally(cause)
                    }
                }

                var call: HttpClientCall? = null
                var caughtException: Throwable? = null

                try {
                    call = proceed(subRequest)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    caughtException = e
                }

                if (call != null) {
                    val response = call.response
                    val status = response.status

                    if (AntiBotDetector.isChallenge(status, response.headers)) {
                        throw AntiBotChallengeException(
                            providerId = providerId,
                            host = host,
                            details = "Anti-bot challenge detected on HTTP ${status.value}",
                        )
                    }

                    val isRetryableStatus = status == HttpStatusCode.TooManyRequests ||
                        status == HttpStatusCode.ServiceUnavailable ||
                        status == HttpStatusCode.BadGateway ||
                        status == HttpStatusCode.GatewayTimeout

                    if (!isRetryableStatus) {
                        finalCall = call
                        break
                    }

                    val error = if (status == HttpStatusCode.TooManyRequests) {
                        val retryAfterHeader = response.headers[HttpHeaders.RetryAfter]
                        val retryAfterMs = RetryAfterParser.parseDelayMs(
                            retryAfterHeader,
                            clock.now().toEpochMilliseconds(),
                        )
                        RateLimitExceededException(
                            providerId = providerId,
                            host = host,
                            retryAfterMs = retryAfterMs,
                        )
                    } else {
                        ProviderNetworkException(
                            providerId = providerId,
                            host = host,
                            message = "HTTP ${status.value} from $host",
                        )
                    }

                    when (val decision = scheduleStep(error)) {
                        is Schedule.Decision.Continue -> {
                            attempt++
                            val delayMs = decision.delay.inWholeMilliseconds
                            scheduleStep = decision.step
                            onRetry?.invoke(attempt, delayMs, "HTTP ${status.value}")
                            Logger.withTag("ProviderResilience").w {
                                "Provider '${providerId.value}' received ${status.value} from $host. Retrying in ${delayMs}ms (attempt $attempt/$maxRetries)"
                            }
                            delayFn(delayMs)
                        }
                        is Schedule.Decision.Done -> {
                            if (error is RateLimitExceededException) {
                                throw error
                            }
                            finalCall = call
                            break
                        }
                    }
                } else if (caughtException != null) {
                    val isRetryableException = caughtException is HttpRequestTimeoutException ||
                        caughtException is ConnectTimeoutException ||
                        caughtException is SocketTimeoutException ||
                        caughtException is IOException

                    if (!isRetryableException) {
                        throw caughtException
                    }

                    when (val decision = scheduleStep(caughtException)) {
                        is Schedule.Decision.Continue -> {
                            attempt++
                            val delayMs = decision.delay.inWholeMilliseconds
                            scheduleStep = decision.step
                            onRetry?.invoke(attempt, delayMs, caughtException.message ?: "Network error")
                            Logger.withTag("ProviderResilience").w {
                                "Provider '${providerId.value}' network error at $host: ${caughtException.message}. Retrying in ${delayMs}ms (attempt $attempt/$maxRetries)"
                            }
                            delayFn(delayMs)
                        }
                        is Schedule.Decision.Done -> {
                            throw caughtException
                        }
                    }
                }
            }

            finalCall
        }
    }
