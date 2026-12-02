package com.pilldev.zenith.data.quickjs

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class QuickJsRuntimePoolTest {
    private object TestAppDispatchers : AppDispatchers {
        override val main: CoroutineDispatcher = Dispatchers.Default
        override val io: CoroutineDispatcher = Dispatchers.IO
        override val default: CoroutineDispatcher = Dispatchers.Default
        override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
    }

    private var virtualTime = 100_000L
    private lateinit var pool: DefaultQuickJsRuntimePool

    @BeforeTest
    fun setUp() {
        virtualTime = 100_000L
        pool = DefaultQuickJsRuntimePool(
            appDispatchers = TestAppDispatchers,
            config = QuickJsPoolConfig(
                memoryLimitBytes = 64L * 1024L * 1024L,
                defaultTimeoutMillis = 10_000L,
                idleTimeoutMillis = 30_000L,
                reapIntervalMillis = 60_000L,
            ),
            timeProvider = { virtualTime },
        )
    }

    @AfterTest
    fun tearDown() {
        pool.close()
    }

    @Test
    fun testBasicEvaluationAndThreadConfinement() =
        runTest {
            val lease = pool.acquire("test-provider")
            try {
                assertEquals("test-provider", lease.key)
                assertEquals(1, pool.activeRuntimeCount)
                assertEquals(0, pool.idleRuntimeCount)

                val result = lease.evaluate<Int>("21 * 2")
                assertEquals(42, result)
            } finally {
                lease.release()
            }

            assertEquals(0, pool.activeRuntimeCount)
            assertEquals(1, pool.idleRuntimeCount)
            assertEquals(1, pool.totalRuntimeCount)
        }

    @Test
    fun testConcurrentIsolatedRuntimesPreventCrossTalk() =
        runTest {
            val task1 = async {
                pool.withRuntime("provider-alpha") { lease ->
                    lease.runConfined { qjs ->
                        qjs.evaluate<String>("globalThis.token = 'ALPHA_PAYLOAD'")
                    }
                    lease.evaluate<String>("globalThis.token")
                }
            }

            val task2 = async {
                pool.withRuntime("provider-beta") { lease ->
                    lease.runConfined { qjs ->
                        qjs.evaluate<String>("globalThis.token = 'BETA_PAYLOAD'")
                    }
                    lease.evaluate<String>("globalThis.token")
                }
            }

            val results = awaitAll(task1, task2)
            assertEquals("ALPHA_PAYLOAD", results[0])
            assertEquals("BETA_PAYLOAD", results[1])
            assertEquals(2, pool.totalRuntimeCount)
        }

    @Test
    fun testMemoryLimitEnforcementAndFaultEviction() =
        runTest {
            val lowMemPool = DefaultQuickJsRuntimePool(
                appDispatchers = TestAppDispatchers,
                config = QuickJsPoolConfig(
                    memoryLimitBytes = 1024L * 1024L, // 1 MiB limit
                    defaultTimeoutMillis = 5_000L,
                ),
                timeProvider = { virtualTime },
            )

            try {
                // Normal execution within 1 MiB succeeds
                val normalResult = lowMemPool.execute("provider-mem") { lease ->
                    lease.evaluate<Int>("5 + 5")
                }
                assertIs<Either.Right<Int>>(normalResult)
                assertEquals(10, normalResult.value)

                // Exceeding 1 MiB memory ceiling triggers typed DomainError.ProviderOutOfMemory
                val oomResult = lowMemPool.execute("provider-mem") { lease ->
                    lease.evaluate<Unit>(
                        """
                        var arr = [];
                        while(true) {
                            arr.push(new Array(10000).fill("exhaust-memory-test-string-payload"));
                        }
                        """.trimIndent()
                    )
                }

                assertIs<Either.Left<DomainError>>(oomResult)
                val error = oomResult.value
                assertIs<DomainError.ProviderOutOfMemory>(error)
                assertEquals("provider-mem", error.providerId)
                assertEquals(1024L * 1024L, error.memoryLimitBytes)

                // Faulted runtime was evicted, new execution succeeds cleanly
                val recoveredResult = lowMemPool.execute("provider-mem") { lease ->
                    lease.evaluate<String>("'recovered'")
                }
                assertIs<Either.Right<String>>(recoveredResult)
                assertEquals("recovered", recoveredResult.value)
            } finally {
                lowMemPool.close()
            }
        }

    @Test
    fun testExecutionTimeoutAndInfiniteLoopPreemption() =
        runTest {
            val result = pool.execute("provider-loop", timeoutMillis = 200L) { lease ->
                lease.evaluate<Unit>("while (true) {}")
            }

            assertIs<Either.Left<DomainError>>(result)
            val error = result.value
            assertIs<DomainError.ProviderExecutionTimeout>(error)
            assertEquals("provider-loop", error.providerId)
            assertEquals(200L, error.timeoutMillis)

            // Runtime remains usable for subsequent expressions
            val subsequent = pool.execute("provider-loop") { lease ->
                lease.evaluate<Int>("10 + 20")
            }
            assertIs<Either.Right<Int>>(subsequent)
            assertEquals(30, subsequent.value)
        }

    @Test
    fun testCatastrophicRegexReDoSPreemption() =
        runTest {
            val result = pool.execute("provider-redos", timeoutMillis = 300L) { lease ->
                // Pathological regex: (a+)+$ against 'aaaaa...X'
                lease.evaluate<Boolean>(
                    "/(a+)+$/.test('aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaX')"
                )
            }

            assertIs<Either.Left<DomainError>>(result)
            val error = result.value
            assertIs<DomainError.ProviderExecutionTimeout>(error)
            assertEquals("provider-redos", error.providerId)
        }

    @Test
    fun testIdleRuntimeReapingAfterTimeout() =
        runTest {
            pool.withRuntime("provider-idle") { lease ->
                lease.evaluate<Int>("1 + 1")
            }

            assertEquals(1, pool.idleRuntimeCount)
            assertEquals(1, pool.totalRuntimeCount)

            // Reaping before 30 seconds idle duration does nothing
            virtualTime += 10_000L
            val reapedEarly = pool.reapIdle(virtualTime)
            assertEquals(0, reapedEarly)
            assertEquals(1, pool.idleRuntimeCount)

            // Reaping after 30 seconds idle duration disposes native runtime
            virtualTime += 25_000L // Total 35 seconds elapsed
            val reaped = pool.reapIdle(virtualTime)
            assertEquals(1, reaped)
            assertEquals(0, pool.idleRuntimeCount)
            assertEquals(0, pool.totalRuntimeCount)

            // Subsequent access transparently recreates the runtime
            val recreatedResult = pool.withRuntime("provider-idle") { lease ->
                lease.evaluate<Int>("40 + 2")
            }
            assertEquals(42, recreatedResult)
            assertEquals(1, pool.totalRuntimeCount)
        }

    @Test
    fun testPoolCloseDisposesAllRuntimes() =
        runTest {
            val lease = pool.acquire("provider-close")
            lease.evaluate<Int>("1 + 2")
            lease.release()

            assertEquals(1, pool.totalRuntimeCount)
            pool.close()

            assertEquals(0, pool.totalRuntimeCount)
            assertFailsWith<IllegalStateException> {
                pool.acquire("provider-close")
            }
        }

    @Test
    fun testConcurrentAccessToSameProviderIsMutuallyExclusive() =
        runTest {
            val executionLog = mutableListOf<String>()
            val job1 = launch {
                pool.withRuntime("provider-shared") { lease ->
                    executionLog.add("job1-start")
                    lease.runConfined { qjs ->
                        qjs.evaluate<String>("globalThis.token = 'JOB_1'")
                    }
                    delay(100)
                    val token = lease.evaluate<String>("globalThis.token")
                    executionLog.add("job1-end:$token")
                }
            }

            val job2 = launch {
                delay(15) // Give job1 time to acquire the lease first
                pool.withRuntime("provider-shared") { lease ->
                    executionLog.add("job2-start")
                    lease.runConfined { qjs ->
                        qjs.evaluate<String>("globalThis.token = 'JOB_2'")
                    }
                    val token = lease.evaluate<String>("globalThis.token")
                    executionLog.add("job2-end:$token")
                }
            }

            joinAll(job1, job2)
            // Mutual exclusion ensures job1 completes uninterrupted before job2 runs
            assertEquals(
                listOf("job1-start", "job1-end:JOB_1", "job2-start", "job2-end:JOB_2"),
                executionLog,
            )
        }

    @Test
    fun testFaultEvictionUnderConcurrentContentionRecoversTransparently() =
        runTest {
            val lowMemPool = DefaultQuickJsRuntimePool(
                appDispatchers = TestAppDispatchers,
                config = QuickJsPoolConfig(
                    memoryLimitBytes = 1024L * 1024L, // 1 MiB limit
                    defaultTimeoutMillis = 5_000L,
                ),
                timeProvider = { virtualTime },
            )

            try {
                var oomObserved = false
                var successObserved = false

                val task1 = launch {
                    val result = lowMemPool.execute("contended-mem") { lease ->
                        delay(20)
                        lease.evaluate<Unit>(
                            """
                            var arr = [];
                            while(true) {
                                arr.push(new Array(10000).fill("exhaust-memory-test-string-payload"));
                            }
                            """.trimIndent()
                        )
                    }
                    assertIs<Either.Left<DomainError>>(result)
                    assertIs<DomainError.ProviderOutOfMemory>(result.value)
                    oomObserved = true
                }

                val task2 = launch {
                    delay(5) // Wait for task1 to acquire the lease
                    val result = lowMemPool.execute("contended-mem") { lease ->
                        lease.evaluate<String>("'clean-after-oom'")
                    }
                    assertIs<Either.Right<String>>(result)
                    assertEquals("clean-after-oom", result.value)
                    successObserved = true
                }

                joinAll(task1, task2)
                assertEquals(true, oomObserved)
                assertEquals(true, successObserved)
            } finally {
                lowMemPool.close()
            }
        }

    @Test
    fun testSynchronousCloseOnUseReleasesLeaseImmediately() =
        runTest {
            assertEquals(0, pool.activeRuntimeCount)
            assertEquals(0, pool.idleRuntimeCount)

            pool.acquire("provider-use").use { lease ->
                assertEquals(1, pool.activeRuntimeCount)
                assertEquals(0, pool.idleRuntimeCount)
                val res = lease.evaluate<Int>("5 * 5")
                assertEquals(25, res)
            }

            // Immediately upon leaving .use { }, active count is 0 and idle is 1
            assertEquals(0, pool.activeRuntimeCount)
            assertEquals(1, pool.idleRuntimeCount)
        }

    @Test
    fun testHighConcurrencyStressMultiProviderAllocations() =
        runTest {
            val providerKeys = listOf("p-alpha", "p-beta", "p-gamma", "p-delta", "p-epsilon")
            val totalTasks = 30

            val tasks = (0 until totalTasks).map { index ->
                val key = providerKeys[index % providerKeys.size]
                async {
                    pool.withRuntime(key) { lease ->
                        val result = lease.evaluate<Int>("$index + 1")
                        assertEquals(index + 1, result)
                    }
                }
            }

            tasks.awaitAll()
            assertEquals(0, pool.activeRuntimeCount)
            assertEquals(5, pool.idleRuntimeCount)
            assertEquals(5, pool.totalRuntimeCount)
        }
}
