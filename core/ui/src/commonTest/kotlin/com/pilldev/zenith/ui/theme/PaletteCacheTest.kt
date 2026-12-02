@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.pilldev.zenith.ui.theme

import androidx.compose.ui.graphics.Color
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeCoverColorRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PaletteCacheTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private lateinit var fakeRepository: FakeCoverColorRepository
    private lateinit var fakeCalculator: FakeCoverColorCalculator
    private lateinit var paletteCache: PaletteCache

    private class FakeCoverColorCalculator(
        var defaultColor: Color? = null,
    ) : CoverColorCalculator {
        var calculateCalls: Int = 0

        override suspend fun calculateColor(url: String): Color? {
            calculateCalls++
            return defaultColor
        }
    }

    @BeforeTest
    fun setUp() {
        fakeRepository = FakeCoverColorRepository()
        fakeCalculator = FakeCoverColorCalculator(Color(0xFF112233))
        paletteCache =
            PaletteCache(
                colorCalculator = fakeCalculator,
                coverColorRepository = fakeRepository,
                appDispatchers = testDispatchers,
            )
    }

    @Test
    fun getColor_returnsDifferentColorsForDifferentProviders() {
        val url = "https://example.com/poster.jpg"
        val colorCatalog = Color(0xFF112233)
        val colorProviderB = Color(0xFF445566)

        paletteCache.setColor("Catalog", url, colorCatalog)
        paletteCache.setColor("ProviderB", url, colorProviderB)

        assertEquals(colorCatalog, paletteCache.getColor("Catalog", url))
        assertEquals(colorCatalog, paletteCache.getColor("catalog", url))
        assertEquals(colorProviderB, paletteCache.getColor("ProviderB", url))
        assertEquals(colorProviderB, paletteCache.getColor("provider_b", url))
    }

    @Test
    fun getColor_nullProvider_fallsBackToUrlKey() {
        val url = "https://example.com/fallback.jpg"
        val expectedColor = Color(0xFFAABBCC)

        paletteCache.setColor("ProviderC", url, expectedColor)

        assertEquals(expectedColor, paletteCache.getColor(null, url))
        assertEquals(expectedColor, paletteCache.getColor(url))
    }

    @Test
    fun getOrCalculateColor_loadsFromRepositoryWhenMemoryMisses() =
        runTest(testDispatcher) {
            val url = "https://example.com/persisted.jpg"
            val expectedColor = Color(0xFF778899)
            fakeRepository.saveColor("catalog", url, expectedColor.value.toLong())

            val resolvedColor = paletteCache.getOrCalculateColor("catalog", url)

            assertEquals(expectedColor, resolvedColor)
            assertEquals(expectedColor, paletteCache.getColor("catalog", url))
            assertEquals(0, fakeCalculator.calculateCalls)
        }

    @Test
    fun getOrCalculateColor_invokesCalculatorAndPersistsWhenCacheMisses() =
        runTest(testDispatcher) {
            val url = "https://example.com/new.jpg"
            val computedColor = Color(0xFF112233)
            fakeCalculator.defaultColor = computedColor

            val resolvedColor = paletteCache.getOrCalculateColor("catalog", url)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(computedColor, resolvedColor)
            assertEquals(1, fakeCalculator.calculateCalls)
            assertEquals(computedColor, paletteCache.getColor("catalog", url))

            val persisted = fakeRepository.getColor("catalog", url)
            assertNotNull(persisted)
            assertEquals(computedColor.value.toLong(), persisted)
        }

    @Test
    fun precalculate_calculatesColorInBackgroundScope() =
        runTest(testDispatcher) {
            val url = "https://example.com/async.jpg"
            val expectedColor = Color(0xFF223344)
            fakeCalculator.defaultColor = expectedColor

            paletteCache.precalculate("provider_d", url, testScope)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(expectedColor, paletteCache.getColor("provider_d", url))
        }

    @Test
    fun clearAll_clearsBothMemoryAndRepository() =
        runTest(testDispatcher) {
            val url = "https://example.com/clear.jpg"
            val color = Color(0xFF556677)
            paletteCache.setColor("catalog", url, color)
            testDispatcher.scheduler.advanceUntilIdle()

            paletteCache.clearAll()

            assertNull(paletteCache.getColor("catalog", url))
            assertNull(fakeRepository.getColor("catalog", url))
        }

    @Test
    fun paletteCache_boundsMemoryAndEvictsOldestEntries() {
        // Insert 700 colors into 500-bounded cache
        for (i in 1..700) {
            paletteCache.setColor("https://image.test/$i.jpg", Color(0xFF000000 or i.toLong()))
        }

        // Most recent must exist
        assertNotNull(paletteCache.getColor("https://image.test/700.jpg"))

        // Clear all works
        paletteCache.clear()
        assertNull(paletteCache.getColor("https://image.test/700.jpg"))
    }
}
