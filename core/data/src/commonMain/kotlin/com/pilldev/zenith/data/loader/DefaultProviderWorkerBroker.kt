package com.pilldev.zenith.data.loader

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import arrow.resilience.CircuitBreaker
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.context.DefaultProviderContext
import com.pilldev.zenith.data.network.AntiBotChallengeException
import com.pilldev.zenith.data.network.ProviderResilienceConfig
import com.pilldev.zenith.data.network.RateLimitExceededException
import com.pilldev.zenith.data.network.TokenBucketRateLimiter
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.StreamExtractorRegistry
import com.pilldev.zenith.provider.ipc.ProviderBrokerOperation
import com.pilldev.zenith.provider.ipc.ProviderBrokerResult
import com.pilldev.zenith.provider.ipc.ProviderWorkerBroker
import com.pilldev.zenith.provider.ipc.ProviderWorkerBrokerResponse
import com.pilldev.zenith.provider.ipc.ProviderWorkerFailureCode
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderMediaStream
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.SettingType
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

public class DefaultProviderWorkerBroker(
    private val manifest: PluginManifest,
    engine: HttpClientEngine,
    private val settingsRepository: ProviderSettingsRepository,
    private val mirrorRepository: MirrorRepository? = null,
    private val streamExtractorRegistry: StreamExtractorRegistry? = null,
    private val circuitBreaker: CircuitBreaker = CircuitBreaker(
        openingStrategy = CircuitBreaker.OpeningStrategy.Count(maxFailures = 5),
        resetTimeout = 10.seconds,
        exponentialBackoffFactor = 2.0,
        maxResetTimeout = 60.seconds,
    ),
    private val rateLimiter: TokenBucketRateLimiter? = manifest.rateLimit?.let {
        TokenBucketRateLimiter(
            maxRequests = it.maxRequests,
            windowMs = it.windowMs,
        )
    },
    resilienceConfig: (ProviderResilienceConfig.() -> Unit)? = null,
) : ProviderWorkerBroker {
    private val logger = Logger.withTag("DefaultProviderWorkerBroker")
    private val _lastDomainError = MutableStateFlow<DomainError?>(null)
    public val lastDomainError: StateFlow<DomainError?> = _lastDomainError.asStateFlow()
    private val _rateLimitCountdownMs = MutableStateFlow<Long?>(null)
    public val rateLimitCountdownMs: StateFlow<Long?> = _rateLimitCountdownMs.asStateFlow()

    private val transportClient = HttpClient(engine) {
        expectSuccess = false
        followRedirects = false
        install(com.pilldev.zenith.data.network.NetworkTrafficInspectorPlugin)
    }
    private val context = DefaultProviderContext(
        providerId = manifest.id,
        rawHttpClient = transportClient,
        settingsRepository = settingsRepository,
        mirrorRepository = mirrorRepository,
        streamExtractorRegistry = streamExtractorRegistry,
        allowedHosts = manifest.hosts,
        resilienceConfig = resilienceConfig,
    )
    private val httpExchange = ProviderBrokerHttpExchange(context.httpClient, manifest)
    private val allowedSettingKeys = buildSet {
        manifest.settingsSchema
            .filterNot { it.type == SettingType.ACTION }
            .forEach { add(it.key) }
        if (manifest.mirrors.isNotEmpty()) {
            add("base_url")
            add("mirror")
        }
        if (manifest.supportedModes.isNotEmpty()) {
            add("providerMode")
        }
    }

    internal fun settingsSnapshot(): Map<String, String> {
        val values = linkedMapOf<String, String>()
        var totalBytes = 0
        if (manifest.supportedModes.isNotEmpty()) {
            val defaultMode = manifest.supportedModes.firstOrNull() ?: "API"
            val storedMode = settingsRepository.getSetting(manifest.id, "providerMode", defaultMode) ?: defaultMode
            val mode = if (storedMode in manifest.supportedModes) storedMode else defaultMode
            values["providerMode"] = mode
            totalBytes += "providerMode".encodeToByteArray().size + mode.encodeToByteArray().size
        }
        manifest.settingsSchema.forEach { spec ->
            if (spec.type == SettingType.ACTION) return@forEach
            val value = settingsRepository.getSetting(manifest.id, spec.key, spec.defaultValue)
            if (value != null) {
                require(value.length <= MAX_SETTING_VALUE_LENGTH) {
                    "Provider setting value exceeds the size limit"
                }
                validateSettingValue(spec.key, value)
                totalBytes += spec.key.encodeToByteArray().size + value.encodeToByteArray().size
                require(totalBytes <= MAX_SETTINGS_SNAPSHOT_BYTES) {
                    "Provider settings exceed the worker initialization limit"
                }
                values[spec.key] = value
            }
        }
        return values
    }

    public suspend fun execute(
        operation: ProviderBrokerOperation,
        requestBody: ByteArray? = null,
    ): Either<DomainError, ProviderWorkerBrokerResponse> =
        try {
            val response = withTimeoutOrNull(REQUEST_TIMEOUT_MILLIS) {
                when (operation) {
                    is ProviderBrokerOperation.HttpRequest -> {
                        val host = try {
                            Url(operation.url).host.trim().lowercase()
                        } catch (_: Throwable) {
                            null
                        }
                        if (rateLimiter != null && !host.isNullOrBlank()) {
                            rateLimiter.acquire(host)
                        }
                        circuitBreaker.protectOrThrow {
                            httpExchange.handle(operation, requestBody)
                        }
                    }
                    is ProviderBrokerOperation.GetSetting -> {
                        validateSettingKey(operation.key)
                        val defaultVal = if (operation.key == "providerMode" && manifest.supportedModes.isNotEmpty()) {
                            manifest.supportedModes.firstOrNull() ?: "API"
                        } else {
                            null
                        }
                        var value = settingsRepository.getSetting(manifest.id, operation.key, defaultVal) ?: defaultVal
                        if (operation.key == "providerMode" && manifest.supportedModes.isNotEmpty() && (value == null || value !in manifest.supportedModes)) {
                            value = defaultVal
                        }
                        require(value == null || value.length <= MAX_SETTING_VALUE_LENGTH) {
                            "Provider setting value exceeds the size limit"
                        }
                        validateSettingValue(operation.key, value)
                        ProviderWorkerBrokerResponse(
                            ProviderBrokerResult.Setting(value),
                        )
                    }
                    is ProviderBrokerOperation.SetSetting -> {
                        validateSettingKey(operation.key)
                        val value = operation.value
                        require(value == null || value.length <= MAX_SETTING_VALUE_LENGTH) {
                            "Provider setting value exceeds the size limit"
                        }
                        validateSettingValue(operation.key, value)
                        settingsRepository.setSetting(manifest.id, operation.key, value)
                        ProviderWorkerBrokerResponse(ProviderBrokerResult.UnitResult)
                    }
                    ProviderBrokerOperation.GetEffectiveMirror -> {
                        val mirror = mirrorRepository?.getEffectiveMirror(manifest.id.value).orEmpty()
                        require(mirror.length <= MAX_URL_LENGTH) { "Provider mirror URL exceeds the size limit" }
                        if (mirror.isNotEmpty()) httpExchange.validateUrl(mirror)
                        ProviderWorkerBrokerResponse(ProviderBrokerResult.Mirror(mirror))
                    }
                    is ProviderBrokerOperation.ResolveStream -> {
                        httpExchange.validateUrl(operation.url)
                        operation.referer?.let(httpExchange::validateUrl)
                        when (val result = context.resolveStream(operation.url, operation.referer)) {
                            is ProviderResult.Success ->
                                ProviderWorkerBrokerResponse(ProviderBrokerResult.Streams(validateStreams(result.data)))
                            is ProviderResult.Failure ->
                                failed(ProviderWorkerFailureCode.BROKER_FAILURE, result.message)
                        }
                    }
                }
            }
            if (response == null) {
                val error = DomainError.ProviderExecutionTimeout(
                    providerId = manifest.id.value,
                    timeoutMillis = REQUEST_TIMEOUT_MILLIS,
                )
                _lastDomainError.value = error
                error.left()
            } else {
                _rateLimitCountdownMs.value = null
                _lastDomainError.value = null
                response.right()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (rejected: CircuitBreaker.ExecutionRejected) {
            logger.w(rejected) { "[${manifest.id.value}] Circuit breaker open: ${rejected.reason}" }
            val resetTimeoutMs = (rejected.state as? CircuitBreaker.State.Open)?.resetTimeout?.inWholeMilliseconds
            val error = DomainError.CircuitOpen(
                message = "Provider '${manifest.id.value}' circuit breaker is open: ${rejected.reason}",
                provider = manifest.id.value,
                resetTimeoutMs = resetTimeoutMs,
                cause = rejected,
            )
            _rateLimitCountdownMs.value = resetTimeoutMs
            _lastDomainError.value = error
            error.left()
        } catch (rateLimitEx: RateLimitExceededException) {
            logger.w(rateLimitEx) { "[${manifest.id.value}] Provider rate-limited: ${rateLimitEx.message}" }
            val error = DomainError.ProviderRateLimited(
                providerId = manifest.id.value,
                host = rateLimitEx.host,
                retryAfterMs = rateLimitEx.retryAfterMs,
                cause = rateLimitEx,
            )
            _rateLimitCountdownMs.value = rateLimitEx.retryAfterMs
            _lastDomainError.value = error
            error.left()
        } catch (antiBotEx: AntiBotChallengeException) {
            logger.w(antiBotEx) { "[${manifest.id.value}] Provider anti-bot challenge: ${antiBotEx.message}" }
            val error = DomainError.ProviderAntiBotChallenge(
                providerId = manifest.id.value,
                host = antiBotEx.host,
                details = antiBotEx.details,
                cause = antiBotEx,
            )
            _lastDomainError.value = error
            error.left()
        } catch (ioError: okio.IOException) {
            logger.w(ioError) { "[${manifest.id.value}] Provider broker network I/O error handling ${operation::class.simpleName}: ${ioError.message}" }
            val error = DomainError.Network(
                message = ioError.message ?: "Provider network I/O error",
                cause = ioError,
            )
            _lastDomainError.value = error
            error.left()
        } catch (error: Exception) {
            logger.e(error) { "[${manifest.id.value}] Provider broker request failed handling ${operation::class.simpleName}" }
            val domainError = DomainError.Unknown(
                message = error.message ?: "Provider broker request failed",
                cause = error,
            )
            _lastDomainError.value = domainError
            domainError.left()
        }

    override suspend fun handle(
        operation: ProviderBrokerOperation,
        requestBody: ByteArray?,
    ): ProviderWorkerBrokerResponse =
        when (val result = execute(operation, requestBody)) {
            is Either.Right -> result.value
            is Either.Left -> {
                val error = result.value
                val code = when (error) {
                    is DomainError.ProviderRateLimited -> ProviderWorkerFailureCode.RESOURCE_LIMIT
                    else -> ProviderWorkerFailureCode.BROKER_FAILURE
                }
                failed(code, error.message)
            }
        }

    public fun close() {
        var failure: Throwable? = null
        try {
            context.httpClient.close()
        } catch (error: Throwable) {
            failure = error
        }
        try {
            transportClient.close()
        } catch (cleanupError: Throwable) {
            failure?.addSuppressed(cleanupError) ?: run { failure = cleanupError }
        }
        failure?.let { throw it }
    }

    private fun validateSettingKey(key: String) {
        require(
            key.length <= MAX_SETTING_KEY_LENGTH &&
                (key in allowedSettingKeys || key == "mirror" || key == "base_url" || key == "providerMode" || key.startsWith("cookies_")),
        ) {
            "Provider setting is not declared in the package manifest: $key"
        }
    }

    private fun validateSettingValue(
        key: String,
        value: String?,
    ) {
        if (value == null) return
        if (key == "providerMode") {
            require(manifest.supportedModes.isEmpty() || value in manifest.supportedModes) {
                "Provider mode setting has an undeclared value: $value"
            }
            return
        }
        val spec = manifest.settingsSchema.firstOrNull { it.key == key } ?: return
        when (spec.type) {
            SettingType.BOOLEAN -> require(value.toBooleanStrictOrNull() != null) {
                "Provider boolean setting has an invalid value"
            }
            SettingType.SELECT -> require(value in spec.options) {
                "Provider choice setting has an undeclared value"
            }
            SettingType.URL -> httpExchange.validateUrl(value)
            SettingType.MIRROR_LIST -> {
                require(spec.allowCustom || value in spec.defaultMirrors) {
                    "Provider mirror setting has an undeclared value"
                }
                httpExchange.validateUrl(value)
            }
            SettingType.ACTION -> error("Provider action is not a setting")
            SettingType.INFO -> error("Provider info block is not a setting")
            SettingType.AUTH_FORM, SettingType.STRING, SettingType.PASSWORD -> Unit
        }
    }

    private fun validateStreams(streams: List<ProviderMediaStream>): List<ProviderMediaStream> {
        require(streams.size <= MAX_STREAM_COUNT) { "Provider returned too many media streams" }
        var totalMetadataLength = 0
        streams.forEach { stream ->
            require(stream.url.length <= MAX_URL_LENGTH) { "Provider stream URL exceeds the size limit" }
            validateStreamUrl(stream.url)
            val quality = stream.quality
            require(quality == null || quality.length <= MAX_STREAM_METADATA_LENGTH) {
                "Provider stream quality exceeds the size limit"
            }
            require(stream.headers.size <= MAX_STREAM_HEADER_COUNT) { "Provider stream has too many headers" }
            stream.headers.forEach { (name, value) ->
                require(name.length <= MAX_HEADER_NAME_LENGTH && value.length <= MAX_HEADER_VALUE_LENGTH) {
                    "Provider stream header exceeds the size limit"
                }
                require(name.none { it.code < 0x20 || it.code == 0x7f }) { "Provider stream header name is invalid" }
                require(value.none { it == '\r' || it == '\n' }) { "Provider stream header is invalid" }
                totalMetadataLength += name.length + value.length
            }
            totalMetadataLength += stream.url.length + (quality?.length ?: 0)
        }
        require(totalMetadataLength <= MAX_RESPONSE_METADATA_LENGTH) {
            "Provider stream results exceed the size limit"
        }
        return streams
    }

    private fun validateStreamUrl(value: String) {
        if (value.startsWith("magnet:", ignoreCase = true)) {
            require(ProviderCapability.TORRENT_SOURCE in manifest.capabilities) {
                "Provider returned a torrent URL without declaring torrent capability"
            }
            require(value.none { it.code < 0x20 || it.code == 0x7f }) { "Provider torrent URL is invalid" }
        } else {
            httpExchange.validateUrl(value)
        }
    }

    private fun failed(
        code: ProviderWorkerFailureCode,
        message: String,
    ): ProviderWorkerBrokerResponse {
        logger.w { "[${manifest.id.value}] Provider broker operation failed ($code): $message" }
        return ProviderWorkerBrokerResponse(ProviderBrokerResult.Failed(code, message.take(MAX_ERROR_MESSAGE_LENGTH)))
    }

    private companion object {
        const val REQUEST_TIMEOUT_MILLIS = 20_000L
        const val MAX_URL_LENGTH = 4_096
        const val MAX_SETTING_KEY_LENGTH = 128
        const val MAX_SETTING_VALUE_LENGTH = 4_096
        const val MAX_SETTINGS_SNAPSHOT_BYTES = 32 * 1024
        const val MAX_ERROR_MESSAGE_LENGTH = 1_024
        const val MAX_STREAM_COUNT = 32
        const val MAX_STREAM_METADATA_LENGTH = 256
        const val MAX_STREAM_HEADER_COUNT = 16
        const val MAX_HEADER_NAME_LENGTH = 128
        const val MAX_HEADER_VALUE_LENGTH = 8 * 1024
        const val MAX_RESPONSE_METADATA_LENGTH = 32 * 1024
    }
}
