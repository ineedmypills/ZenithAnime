package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultExtensionRepoRepositoryTest {
    private lateinit var database: ZenithDatabase
    private lateinit var dao: ZenithSettingsDao

    private val testDispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = Dispatchers.Unconfined
            override val io: CoroutineDispatcher = Dispatchers.Unconfined
            override val default: CoroutineDispatcher = Dispatchers.Unconfined
            override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
        }

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        dao = database.settingsDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `initializes with empty repository list when unconfigured`() =
        runBlocking {
            val repo = DefaultExtensionRepoRepository(dao, testDispatchers)
            assertEquals(emptyList(), repo.getAllRepositories())
            assertEquals(emptyList(), repo.repositories.value)
        }

    @Test
    fun `add and remove repositories updates state flow and persistence`() =
        runBlocking {
            val repo = DefaultExtensionRepoRepository(dao, testDispatchers)
            val customUrl = "https://custom.example/repo/index.json"

            assertTrue(repo.addRepository(customUrl))
            assertEquals(listOf(customUrl), repo.getAllRepositories())

            // Duplicate rejected
            assertFalse(repo.addRepository(customUrl))

            // Blank rejected
            assertFalse(repo.addRepository("   "))

            assertTrue(repo.removeRepository(customUrl))
            assertEquals(emptyList(), repo.getAllRepositories())
        }

    @Test
    fun `persists added repositories across instantiation`() =
        runBlocking {
            val customUrl = "https://custom.example/repo/index.json"
            val repo = DefaultExtensionRepoRepository(dao, testDispatchers)
            assertTrue(repo.addRepository(customUrl))

            val reloaded = DefaultExtensionRepoRepository(dao, testDispatchers)
            assertEquals(listOf(customUrl), reloaded.getAllRepositories())
            assertEquals(listOf(customUrl), reloaded.repositories.value)
        }
}
