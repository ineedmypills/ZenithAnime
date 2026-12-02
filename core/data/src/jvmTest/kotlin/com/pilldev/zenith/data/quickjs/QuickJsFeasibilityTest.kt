package com.pilldev.zenith.data.quickjs

import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.QuickJsException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class QuickJsFeasibilityTest {
    @Test
    fun testQuickJsInitializationAndBasicEvaluation() =
        runTest {
            val dispatcher = Dispatchers.Default.limitedParallelism(1)
            val quickJs = QuickJs.create(dispatcher)
            try {
                quickJs.memoryLimit = 64L * 1024L * 1024L
                val result = quickJs.evaluate<Int>("20 + 22")
                assertEquals(42, result)
            } finally {
                quickJs.close()
                assertTrue(quickJs.isClosed)
            }
        }

    @Test
    fun testQuickJsEvaluationTimeoutInterruptsInfiniteLoop() =
        runTest {
            val dispatcher = Dispatchers.Default.limitedParallelism(1)
            val quickJs = QuickJs.create(dispatcher)
            try {
                quickJs.memoryLimit = 64L * 1024L * 1024L
                quickJs.evaluationTimeoutMillis = 200L
                assertFailsWith<QuickJsException> {
                    quickJs.evaluate<Unit>("while (true) {}")
                }
            } finally {
                quickJs.close()
                assertTrue(quickJs.isClosed)
            }
        }

    @Test
    fun testQuickJsMemoryLimitThrowsOnExhaustion() =
        runTest {
            val dispatcher = Dispatchers.Default.limitedParallelism(1)
            val quickJs = QuickJs.create(dispatcher)
            try {
                // Set 1 MiB memory limit
                quickJs.memoryLimit = 1024L * 1024L
                val exc = assertFailsWith<QuickJsException> {
                    quickJs.evaluate<Unit>(
                        """
                        var arr = [];
                        while(true) {
                            arr.push(new Array(10000).fill("exhaust-memory-test-string-payload"));
                        }
                        """.trimIndent()
                    )
                }
                assertTrue(exc.message?.contains("out of memory", ignoreCase = true) == true)
            } finally {
                quickJs.close()
                assertTrue(quickJs.isClosed)
            }
        }
}
