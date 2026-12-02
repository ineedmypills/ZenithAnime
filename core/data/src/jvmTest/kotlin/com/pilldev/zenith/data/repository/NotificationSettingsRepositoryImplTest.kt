package com.pilldev.zenith.data.repository

import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationSettingsRepositoryImplTest {
    private lateinit var database: ZenithDatabase
    private lateinit var dao: ZenithSettingsDao
    private lateinit var repository: NotificationSettingsRepositoryImpl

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
        repository = NotificationSettingsRepositoryImpl(dao, testDispatchers)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun defaultSettings_allEnabledByDefault() {
        assertTrue(repository.notificationsEnabled.value)
        assertTrue(repository.notifyDownloads.value)
        assertTrue(repository.notifyImports.value)
        assertTrue(repository.notifyNewEpisodes.value)
        assertTrue(repository.notifyNewSeasons.value)
        assertTrue(repository.hapticFeedbackEnabled.value)
    }

    @Test
    fun setNotificationsEnabled_updatesStateFlowAndPersists() =
        runTest {
            repository.setNotificationsEnabled(false)
            assertFalse(repository.notificationsEnabled.value)
            assertFalse(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_NOTIFICATIONS_ENABLED, true))

            repository.setNotificationsEnabled(true)
            assertTrue(repository.notificationsEnabled.value)
            assertTrue(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_NOTIFICATIONS_ENABLED, false))
        }

    @Test
    fun setChannelPreferences_updatesStateFlowAndPersists() =
        runTest {
            repository.setNotifyDownloads(false)
            assertFalse(repository.notifyDownloads.value)
            assertFalse(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_NOTIFY_DOWNLOADS, true))

            repository.setNotifyImports(false)
            assertFalse(repository.notifyImports.value)
            assertFalse(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_NOTIFY_IMPORTS, true))

            repository.setNotifyNewEpisodes(false)
            assertFalse(repository.notifyNewEpisodes.value)
            assertFalse(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_NOTIFY_NEW_EPISODES, true))

            repository.setNotifyNewSeasons(false)
            assertFalse(repository.notifyNewSeasons.value)
            assertFalse(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_NOTIFY_NEW_SEASONS, true))
        }

    @Test
    fun setHapticFeedbackEnabled_updatesStateFlowAndPersists() =
        runTest {
            repository.setHapticFeedbackEnabled(false)
            assertFalse(repository.hapticFeedbackEnabled.value)
            assertFalse(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_HAPTIC_FEEDBACK_ENABLED, true))

            repository.setHapticFeedbackEnabled(true)
            assertTrue(repository.hapticFeedbackEnabled.value)
            assertTrue(dao.getBoolean(NotificationSettingsRepositoryImpl.KEY_HAPTIC_FEEDBACK_ENABLED, false))
        }

    @Test
    fun repositoryRecreation_readsPersistedValues() =
        runTest {
            repository.setNotificationsEnabled(false)
            repository.setNotifyDownloads(false)
            repository.setHapticFeedbackEnabled(false)

            val newRepository = NotificationSettingsRepositoryImpl(dao, testDispatchers)
            assertFalse(newRepository.notificationsEnabled.value)
            assertFalse(newRepository.notifyDownloads.value)
            assertTrue(newRepository.notifyImports.value)
            assertFalse(newRepository.hapticFeedbackEnabled.value)
        }
}
