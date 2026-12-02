package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoverColorRepositoryImplTest {
    private lateinit var database: ZenithDatabase
    private lateinit var settingsDao: ZenithSettingsDao
    private lateinit var repository: CoverColorRepositoryImpl

    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    @BeforeTest
    fun setUp() {
        database = createInMemoryTestDatabase()
        settingsDao = database.settingsDao()
        repository = CoverColorRepositoryImpl(settingsDao, testDispatchers)
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun getColor_returnsNullWhenNotSaved() =
        runTest {
            assertNull(repository.getColor("catalog", "https://example.com/poster.jpg"))
        }

    @Test
    fun saveColor_and_getColor_returnsSavedArgb() =
        runTest {
            val url = "https://example.com/poster.jpg"
            val argb = 0xFF112233L

            repository.saveColor("Catalog", url, argb)

            assertEquals(argb, repository.getColor("Catalog", url))
            assertEquals(argb, repository.getColor("catalog", url))
            assertEquals(argb, repository.getColor(" CATALOG ", url))
        }

    @Test
    fun differentProviders_storedSeparately() =
        runTest {
            val url = "https://example.com/shared_anime_poster.jpg"
            val argbShiki = 0xFF111111L
            val argbProviderB = 0xFF222222L

            repository.saveColor("catalog", url, argbShiki)
            repository.saveColor("provider_b", url, argbProviderB)

            assertEquals(argbShiki, repository.getColor("catalog", url))
            assertEquals(argbProviderB, repository.getColor("provider_b", url))
        }

    @Test
    fun getAllColors_returnsOnlyCoverColorsWithoutPrefix() =
        runTest {
            settingsDao.putString("regular_app_setting", "some_value")
            val url1 = "https://example.com/1.jpg"
            val url2 = "https://example.com/2.jpg"

            repository.saveColor("catalog", url1, 100L)
            repository.saveColor("provider_b", url2, 200L)

            val all = repository.getAllColors()
            assertEquals(2, all.size)
            assertEquals(100L, all["catalog|$url1"])
            assertEquals(200L, all["provider_b|$url2"])
        }

    @Test
    fun clear_removesOnlyCoverColors() =
        runTest {
            settingsDao.putString("keep_this_setting", "important")
            val url = "https://example.com/poster.jpg"
            repository.saveColor("catalog", url, 42L)

            repository.clear()

            assertNull(repository.getColor("catalog", url))
            assertEquals("important", settingsDao.getString("keep_this_setting"))
        }
}
