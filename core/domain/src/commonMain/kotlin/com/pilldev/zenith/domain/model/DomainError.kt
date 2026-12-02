package com.pilldev.zenith.domain.model

public sealed interface DomainError {
    public val message: String
    public val cause: Throwable?

    public data class Network(
        override val message: String,
        override val cause: Throwable? = null,
        val httpCode: Int? = null,
    ) : DomainError

    public data class NotFound(
        override val message: String,
        override val cause: Throwable? = null,
    ) : DomainError

    public data class Parsing(
        override val message: String,
        override val cause: Throwable? = null,
    ) : DomainError

    public data class Auth(
        override val message: String,
        override val cause: Throwable? = null,
    ) : DomainError

    public data class Storage(
        override val message: String,
        override val cause: Throwable? = null,
    ) : DomainError

    public data class RateLimited(
        override val message: String,
        override val cause: Throwable? = null,
        val retryAfterSeconds: Long? = null,
    ) : DomainError

    public data class CircuitOpen(
        override val message: String,
        override val cause: Throwable? = null,
        val provider: String,
        val resetTimeoutMs: Long? = null,
    ) : DomainError

    public data class Security(
        override val message: String,
        override val cause: Throwable? = null,
    ) : DomainError

    public data class ProviderSdkIncompatible(
        val providerId: String,
        val providerSdkVersion: String,
        val supportedSdkVersion: String,
    ) : DomainError {
        override val message: String =
            "Provider '$providerId' requires SDK $providerSdkVersion; this app supports SDK $supportedSdkVersion"
        override val cause: Throwable? = null
    }

    public data class ProviderOutOfMemory(
        val providerId: String,
        val memoryLimitBytes: Long = 64L * 1024L * 1024L,
        override val message: String =
            "Provider '$providerId' exceeded memory limit of ${memoryLimitBytes / (1024 * 1024)} MiB",
        override val cause: Throwable? = null,
    ) : DomainError

    public data class ProviderExecutionTimeout(
        val providerId: String,
        val timeoutMillis: Long,
        override val message: String =
            "Provider '$providerId' execution timed out after ${timeoutMillis}ms",
        override val cause: Throwable? = null,
    ) : DomainError

    public data class ProviderRateLimited(
        val providerId: String,
        val host: String,
        val retryAfterMs: Long? = null,
        override val message: String =
            "Provider '$providerId' rate-limited by host '$host'" +
                if (retryAfterMs != null) " (retry-after: ${retryAfterMs}ms)" else "",
        override val cause: Throwable? = null,
    ) : DomainError

    public data class ProviderAntiBotChallenge(
        val providerId: String,
        val host: String,
        val details: String = "Anti-bot challenge detected",
        override val message: String =
            "Provider '$providerId' encountered anti-bot challenge at host '$host': $details",
        override val cause: Throwable? = null,
    ) : DomainError

    public data class Unknown(
        override val message: String,
        override val cause: Throwable? = null,
    ) : DomainError
}
