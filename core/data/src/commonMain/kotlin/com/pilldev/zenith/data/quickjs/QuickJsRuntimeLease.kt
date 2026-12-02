package com.pilldev.zenith.data.quickjs

import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Represents a temporary active lease on an isolated [QuickJs] runtime.
 * Guarantees strict thread confinement and updates usage timestamps upon release.
 */
public interface QuickJsRuntimeLease : AutoCloseable {
    public val key: String
    public val quickJs: QuickJs
    public val dispatcher: CoroutineDispatcher
    public val isClosed: Boolean

    /**
     * Executes [block] ensuring strict thread confinement on [dispatcher].
     */
    public suspend fun <T> runConfined(block: suspend (QuickJs) -> T): T

    /**
     * Releases this lease back to the pool in a suspending context.
     */
    public suspend fun release()

    override fun close()
}

/**
 * Evaluates JavaScript [code] with strict thread confinement on the lease's dedicated dispatcher.
 */
public suspend inline fun <reified T> QuickJsRuntimeLease.evaluate(
    code: String,
    filename: String = "main.js",
    asModule: Boolean = false,
): T =
    withContext(dispatcher) {
        check(!isClosed) { "Cannot evaluate on closed lease for '$key'" }
        quickJs.evaluate<T>(code = code, filename = filename, asModule = asModule)
    }

/**
 * Evaluates compiled QuickJS [bytecode] with strict thread confinement on the lease's dedicated dispatcher.
 */
public suspend inline fun <reified T> QuickJsRuntimeLease.evaluate(
    bytecode: ByteArray,
): T =
    withContext(dispatcher) {
        check(!isClosed) { "Cannot evaluate on closed lease for '$key'" }
        quickJs.evaluate<T>(bytecode = bytecode)
    }
