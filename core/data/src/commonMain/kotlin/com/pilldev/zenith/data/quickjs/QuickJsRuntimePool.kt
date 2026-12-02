package com.pilldev.zenith.data.quickjs

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.dokar.quickjs.QuickJsException
import com.dokar.quickjs.QuickJsInterruptedException
import com.pilldev.zenith.domain.model.DomainError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive
import kotlin.coroutines.coroutineContext
import kotlin.time.Clock

/**
 * Manages an in-process pool of isolated [com.dokar.quickjs.QuickJs] runtimes.
 *
 * Each runtime enforces:
 * - Strict thread confinement: dedicated single-threaded dispatcher (`limitedParallelism(1)`).
 * - Dedicated heap ceiling: capped at 64 MiB by default (`JS_SetMemoryLimit`).
 * - Execution deadline preemption: `JS_SetInterruptHandler` aborts runaway loops or ReDoS.
 * - Automatic disposal: idle runtimes are closed and garbage-collected after 30 seconds of inactivity.
 */
public interface QuickJsRuntimePool : AutoCloseable {
    public val config: QuickJsPoolConfig
    public val activeRuntimeCount: Int
    public val idleRuntimeCount: Int
    public val totalRuntimeCount: Int

    /**
     * Acquires a lease on an isolated runtime for [key].
     * Creates a new isolated runtime if none currently exists.
     */
    public suspend fun acquire(key: String): QuickJsRuntimeLease

    /**
     * Evicts and terminates the runtime for [key], freeing its native resources immediately.
     */
    public suspend fun evict(key: String)

    /**
     * Scans for and disposes runtimes that have been idle longer than [QuickJsPoolConfig.idleTimeoutMillis].
     * @param nowMillis Epoch milliseconds against which idle durations are evaluated.
     * @return Number of runtimes disposed during this sweep.
     */
    public suspend fun reapIdle(nowMillis: Long = Clock.System.now().toEpochMilliseconds()): Int

    override fun close()
}

/**
 * Borrows an isolated runtime for [key], invokes [block], and reliably releases the lease in `finally`.
 */
public suspend inline fun <T> QuickJsRuntimePool.withRuntime(
    key: String,
    crossinline block: suspend (QuickJsRuntimeLease) -> T,
): T {
    val lease = acquire(key)
    return try {
        block(lease)
    } finally {
        lease.release()
    }
}

/**
 * Executes [block] on an isolated runtime for [key], mapping any runtime error into a typed [DomainError].
 */
public suspend inline fun <T> QuickJsRuntimePool.execute(
    key: String,
    timeoutMillis: Long? = null,
    crossinline block: suspend (QuickJsRuntimeLease) -> T,
): Either<DomainError, T> =
    try {
        withRuntime(key) { lease ->
            if (timeoutMillis != null) {
                val previousTimeout = lease.quickJs.evaluationTimeoutMillis
                lease.quickJs.evaluationTimeoutMillis = timeoutMillis
                try {
                    block(lease).right()
                } finally {
                    lease.quickJs.evaluationTimeoutMillis = previousTimeout
                }
            } else {
                block(lease).right()
            }
        }
    } catch (e: CancellationException) {
        if (!coroutineContext.isActive) {
            throw e
        } else {
            DomainError
                .Unknown(
                    message = "QuickJS runtime for '$key' was interrupted or closed: ${e.message}",
                    cause = e,
                ).left()
        }
    } catch (e: QuickJsInterruptedException) {
        DomainError
            .ProviderExecutionTimeout(
                providerId = key,
                timeoutMillis = timeoutMillis ?: config.defaultTimeoutMillis,
                cause = e,
            ).left()
    } catch (e: QuickJsException) {
        if (e.message?.contains("out of memory", ignoreCase = true) == true) {
            evict(key)
            DomainError
                .ProviderOutOfMemory(
                    providerId = key,
                    memoryLimitBytes = config.memoryLimitBytes,
                    cause = e,
                ).left()
        } else if (e.message?.contains("interrupted", ignoreCase = true) == true) {
            DomainError
                .ProviderExecutionTimeout(
                    providerId = key,
                    timeoutMillis = timeoutMillis ?: config.defaultTimeoutMillis,
                    cause = e,
                ).left()
        } else {
            DomainError
                .Parsing(
                    message = "QuickJS evaluation error in '$key': ${e.message}",
                    cause = e,
                ).left()
        }
    } catch (e: Exception) {
        DomainError
            .Unknown(
                message = "QuickJS unexpected error in '$key': ${e.message}",
                cause = e,
            ).left()
    }
