package com.pilldev.zenith.data.quickjs

/**
 * Configuration options for the in-process [QuickJsRuntimePool].
 *
 * @property memoryLimitBytes Maximum heap size allocated to a single QuickJS runtime instance (default 64 MiB).
 * @property defaultTimeoutMillis Default timeout in milliseconds for evaluating JavaScript expressions (default 10s).
 * @property idleTimeoutMillis Duration in milliseconds after which an unused runtime is garbage collected (default 30s).
 * @property reapIntervalMillis Interval in milliseconds between idle runtime eviction sweeps (default 5s).
 */
public data class QuickJsPoolConfig(
    val memoryLimitBytes: Long = DEFAULT_MEMORY_LIMIT_BYTES,
    val defaultTimeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    val idleTimeoutMillis: Long = DEFAULT_IDLE_TIMEOUT_MILLIS,
    val reapIntervalMillis: Long = DEFAULT_REAP_INTERVAL_MILLIS,
) {
    public companion object {
        public const val DEFAULT_MEMORY_LIMIT_BYTES: Long = 64L * 1024L * 1024L // 64 MiB
        public const val DEFAULT_TIMEOUT_MILLIS: Long = 10_000L // 10s
        public const val DEFAULT_IDLE_TIMEOUT_MILLIS: Long = 30_000L // 30s
        public const val DEFAULT_REAP_INTERVAL_MILLIS: Long = 5_000L // 5s
    }
}
