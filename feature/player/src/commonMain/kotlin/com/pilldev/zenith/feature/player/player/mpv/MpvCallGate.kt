package com.pilldev.zenith.feature.player.player.mpv

import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi

/**
 * Lock-free gate that prevents native libmpv calls from racing with handle destruction.
 *
 * Once [beginClosing] is called, new [withCall] entries immediately take [onClosed] without
 * entering native code, while [closeWhenIdle] waits until all already-admitted calls exit.
 */
@OptIn(ExperimentalAtomicApi::class)
internal class MpvCallGate {
    private val state = AtomicInt(0)

    val isClosing: Boolean
        get() = (state.load() and CLOSING_BIT) != 0

    val activeCallCount: Int
        get() = state.load() and COUNT_MASK

    fun reopen() {
        state.store(0)
    }

    fun beginClosing(): Boolean {
        while (true) {
            val current = state.load()
            if ((current and CLOSING_BIT) != 0) return false
            if (state.compareAndSet(current, current or CLOSING_BIT)) return true
        }
    }

    inline fun <T> withCall(
        onClosed: () -> T,
        block: () -> T,
    ): T {
        if (!tryEnter()) return onClosed()
        return try {
            block()
        } finally {
            exit()
        }
    }

    fun closeWhenIdle(
        onWaitStep: () -> Unit = {},
        destroy: () -> Unit,
    ) {
        beginClosing()
        while ((state.load() and COUNT_MASK) != 0) {
            onWaitStep()
        }
        destroy()
    }

    @PublishedApi
    internal fun tryEnter(): Boolean {
        while (true) {
            val current = state.load()
            if ((current and CLOSING_BIT) != 0) return false
            val count = current and COUNT_MASK
            if (count == COUNT_MASK) return false
            if (state.compareAndSet(current, current + 1)) return true
        }
    }

    @PublishedApi
    internal fun exit() {
        while (true) {
            val current = state.load()
            val count = current and COUNT_MASK
            if (count == 0) return
            val next = (current and CLOSING_BIT) or (count - 1)
            if (state.compareAndSet(current, next)) return
        }
    }

    private companion object {
        const val CLOSING_BIT = 1 shl 30
        const val COUNT_MASK = CLOSING_BIT - 1
    }
}
