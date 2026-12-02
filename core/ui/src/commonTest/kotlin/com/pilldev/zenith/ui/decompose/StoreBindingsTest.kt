package com.pilldev.zenith.ui.decompose

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StoreBindingsTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private data class TestState(
        val count: Int = 0
    )

    private sealed interface TestIntent {
        data class Increment(
            val amount: Int
        ) : TestIntent
    }

    private fun createTestStore(factory: StoreFactory = DefaultStoreFactory()): Store<TestIntent, TestState, Nothing> =
        factory.create(
            name = "TestStore",
            initialState = TestState(0),
            executorFactory = {
                object : com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor<TestIntent, Unit, TestState, Int, Nothing>(
                    testDispatcher,
                ) {
                    override fun executeIntent(intent: TestIntent) {
                        when (intent) {
                            is TestIntent.Increment -> dispatch(intent.amount)
                        }
                    }
                }
            },
            reducer = { message: Int -> copy(count = count + message) },
        )

    @Test
    fun asValue_initializesWithCurrentStateAndUpdatesReactively() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val store = createTestStore()
            val value = context.asValue(store, testDispatcher)

            assertEquals(0, value.value.count)

            store.accept(TestIntent.Increment(5))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(5, value.value.count)
        }

    @Test
    fun asValue_stopsUpdatingWhenLifecycleIsDestroyed() =
        runTest(testDispatcher) {
            val lifecycle = LifecycleRegistry()
            val context = DefaultComponentContext(lifecycle)
            lifecycle.resume()

            val store = createTestStore()
            val value = context.asValue(store, testDispatcher)

            assertEquals(0, value.value.count)

            store.accept(TestIntent.Increment(10))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(10, value.value.count)

            lifecycle.destroy()

            store.accept(TestIntent.Increment(5))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(10, value.value.count)
        }
}
