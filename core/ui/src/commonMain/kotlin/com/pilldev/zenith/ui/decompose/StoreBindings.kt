package com.pilldev.zenith.ui.decompose

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.extensions.coroutines.bind
import com.arkivanov.mvikotlin.extensions.coroutines.states
import kotlin.coroutines.CoroutineContext

/**
 * Binds a [Store] state flow to a Decompose [Value], automatically managing its lifecycle
 * and unbinding on component destroy.
 */
public fun <State : Any> ComponentContext.asValue(
    store: Store<*, State, *>,
    mainContext: CoroutineContext,
): Value<State> {
    val value = MutableValue(store.state)
    val binder =
        bind(mainContext) {
            store.states bindTo { state ->
                value.value = state
            }
        }
    binder.start()
    lifecycle.doOnDestroy {
        binder.stop()
    }
    return value
}
