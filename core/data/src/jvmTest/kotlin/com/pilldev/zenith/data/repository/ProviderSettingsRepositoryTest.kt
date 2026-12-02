package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProviderSettingsRepositoryTest {
    private lateinit var database: ZenithDatabase
    private lateinit var dao: ZenithSettingsDao
    private lateinit var repository: DefaultProviderSettingsRepository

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
        repository = DefaultProviderSettingsRepository(dao, testDispatchers)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun getSetting_returnsDefaultWhenNotSet() {
        val value = repository.getSetting(ProviderId("provider_b"), "mirror", "default_mirror")
        assertEquals("default_mirror", value)
    }

    @Test
    fun setAndGetSetting_persistsCorrectly() {
        val providerId = ProviderId("custom_plugin")
        repository.setSetting(providerId, "api_key", "secret_123")
        val value = repository.getSetting(providerId, "api_key")
        assertEquals("secret_123", value)
    }

    @Test
    fun setSettingNull_removesValue() {
        val providerId = ProviderId("custom_plugin")
        repository.setSetting(providerId, "token", "token_val")
        assertEquals("token_val", repository.getSetting(providerId, "token"))

        repository.setSetting(providerId, "token", null)
        assertNull(repository.getSetting(providerId, "token"))
    }

    @Test
    fun observeSetting_emitsUpdates() =
        runBlocking {
            val providerId = ProviderId("provider_a")
            repository.setSetting(providerId, "domain", "example.com")
            val initial = repository.observeSetting(providerId, "domain").first()
            assertEquals("example.com", initial)
        }

    @Test
    fun observeSetting_isScopedToProviderAndKeyAndSuppressesDuplicateValues() =
        runBlocking {
            val providerId = ProviderId("provider-a")
            val emissions = mutableListOf<String?>()
            val observer =
                launch(Dispatchers.Unconfined) {
                    repository.observeSetting(providerId, "setting", "default").collect(emissions::add)
                }
            try {
                repository.setSetting(ProviderId("provider-b"), "setting", "unrelated")
                repository.setSetting(providerId, "different-setting", "unrelated")
                yield()
                assertEquals(listOf<String?>("default"), emissions)

                repository.setSetting(providerId, "setting", "selected")
                repository.setSetting(providerId, "setting", "selected")
                yield()
                assertEquals(listOf<String?>("default", "selected"), emissions)
            } finally {
                observer.cancel()
            }
        }
}
