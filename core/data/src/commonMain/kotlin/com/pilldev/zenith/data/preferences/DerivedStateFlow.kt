package com.pilldev.zenith.data.preferences

import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@OptIn(kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi::class)
@Suppress("OPT_IN_USAGE")
public class DerivedStateFlow<T, R>(
    private val source: StateFlow<T>,
    private val transform: (T) -> R,
) : StateFlow<R> {
    override val replayCache: List<R>
        get() = listOf(value)

    override val value: R
        get() = transform(source.value)

    override suspend fun collect(collector: FlowCollector<R>): Nothing {
        source
            .map(transform)
            .distinctUntilChanged()
            .collect(collector)
        error("StateFlow collector returned unexpectedly")
    }
}

public fun <T, R> StateFlow<T>.mapState(transform: (T) -> R): StateFlow<R> = DerivedStateFlow(this, transform)
