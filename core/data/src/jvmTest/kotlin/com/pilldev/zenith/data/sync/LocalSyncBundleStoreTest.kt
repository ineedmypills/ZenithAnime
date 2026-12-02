package com.pilldev.zenith.data.sync

import com.pilldev.zenith.data.local.BookmarkEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.local.entity.WatchHistoryEntity
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.model.SyncAppSettings
import com.pilldev.zenith.domain.model.SyncBookmarkItem
import com.pilldev.zenith.domain.model.SyncExtensionState
import com.pilldev.zenith.domain.model.SyncHistoryItem
import com.pilldev.zenith.domain.model.SyncLibrary
import com.pilldev.zenith.domain.model.SyncProviderPackage
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeCatalogProvider
import com.pilldev.zenith.domain.testing.FakeExtensionRepoRepository
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderLoader
import com.pilldev.zenith.domain.testing.FakeThemeSettingsDelegate
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.toByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LocalSyncBundleStoreTest {
    private val testAppDispatchers = object : AppDispatchers {
        override val main = Dispatchers.Unconfined
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val unconfined = Dispatchers.Unconfined
    }

    private lateinit var database: ZenithDatabase
    private lateinit var bookmarkDao: ZenithBookmarkDao
    private lateinit var watchHistoryDao: ZenithWatchHistoryDao
    private lateinit var settingsDao: ZenithSettingsDao

    private val fakePlayerSettings = FakePlayerSettingsRepository()
    private val fakeExtensionRepo = FakeExtensionRepoRepository()
    private val fakeTheme = FakeThemeSettingsDelegate()
    private val fakeProviderLoader = FakeProviderLoader()

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        bookmarkDao = database.bookmarkDao()
        watchHistoryDao = database.watchHistoryDao()
        settingsDao = database.settingsDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun buildLocalSyncBundle_assemblesAllEntitiesAndTheme() =
        runTest {
            bookmarkDao.insertBookmark(BookmarkEntity(mediaId = "101", status = "watching", animeJson = "{}", timestamp = 1111L))
            watchHistoryDao.insertWatchHistory(WatchHistoryEntity(mediaId = "101", episodeNumber = 1, position = 120, duration = 240, timestamp = 2222L))
            fakeExtensionRepo.addRepository("https://repo.example.com/index.json")

            fakeTheme.setThemeMode(ThemeMode.EXPRESSIVE)
            fakeTheme.setAmoledMode(true)
            fakeTheme.setBlurEnabled(false)

            val store = LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                playerSettingsRepositoryProvider = { fakePlayerSettings },
                extensionRepoRepositoryProvider = { fakeExtensionRepo },
                themeSettingsDelegateProvider = { fakeTheme },
                providerLoaderProvider = { fakeProviderLoader },
            )

            val bundle = store.buildLocalSyncBundle().getOrNull() ?: error("Bundle creation failed")

            assertEquals(1, bundle.library.bookmarks.size)
            assertEquals("101", bundle.library.bookmarks[0].mediaId)
            assertEquals("watching", bundle.library.bookmarks[0].status)

            assertEquals(1, bundle.history.size)
            assertEquals("101", bundle.history[0].mediaId)
            assertEquals(1, bundle.history[0].episodeNumber)
            assertEquals(120L, bundle.history[0].position)

            assertEquals(listOf("https://repo.example.com/index.json"), bundle.extensionRepositories)

            assertEquals(ThemeMode.EXPRESSIVE.name, bundle.appSettings.themeMode)
            assertTrue(bundle.appSettings.isAmoled)
            assertFalse(bundle.appSettings.isBlurEnabled)
        }

    @Test
    fun applyMergedSyncBundle_persistsMergedEntitiesIntoDatabase() =
        runTest {
            val store = LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                playerSettingsRepositoryProvider = { fakePlayerSettings },
                extensionRepoRepositoryProvider = { fakeExtensionRepo },
                themeSettingsDelegateProvider = { fakeTheme },
                providerLoaderProvider = { fakeProviderLoader },
            )

            val incomingBundle = ZenithSyncBundle(
                version = 1,
                timestamp = 9999L,
                library = SyncLibrary(
                    bookmarks = listOf(
                        SyncBookmarkItem(mediaId = "202", status = "completed", animeJson = "{\"title\":\"Sample\"}", updatedAt = 3333L),
                    ),
                ),
                history = listOf(
                    SyncHistoryItem(mediaId = "202", episodeNumber = 2, position = 300, duration = 300, timestamp = 4444L, isCompleted = true),
                ),
                appSettings = SyncAppSettings(
                    playerSettings = null,
                    themeMode = ThemeMode.ZENITH.name,
                    isAmoled = false,
                    isBlurEnabled = true,
                    updatedAt = 5555L,
                ),
                extensionRepositories = listOf("https://imported.repo/index.json"),
                extensionState = SyncExtensionState(
                    activeProviders = listOf("catalog"),
                    providerSettings = mapOf("provider_a" to mapOf("token" to "secret")),
                ),
            )

            val result = store.applyMergedSyncBundle(incomingBundle)
            assertTrue(result is arrow.core.Either.Right)

            val bookmarks = bookmarkDao.getAllBookmarks().first()
            assertEquals(1, bookmarks.size)
            assertEquals("202", bookmarks[0].mediaId)
            assertEquals("completed", bookmarks[0].status)

            val history = watchHistoryDao.getAllWatchHistory().first()
            assertEquals(1, history.size)
            assertEquals("202", history[0].mediaId)
            assertEquals(2, history[0].episodeNumber)
            assertEquals(300L, history[0].position)

            assertEquals(listOf("https://imported.repo/index.json"), fakeExtensionRepo.getAllRepositories())

            assertEquals(ThemeMode.ZENITH, fakeTheme.getThemeMode())
            assertFalse(fakeTheme.isAmoledMode())
            assertTrue(fakeTheme.isBlurEnabled())
        }

    @Test
    fun buildLocalSyncBundle_failsWhenProviderPackageBackupIsUnavailable() =
        runTest {
            val store = LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
            )

            val result = store.buildLocalSyncBundle()

            assertTrue(result is arrow.core.Either.Left)
            assertTrue((result as arrow.core.Either.Left).value is DomainError.Storage)
        }

    @Test
    fun applyMergedSyncBundle_rejectsPackageChecksumMismatchBeforeApplyingBundle() =
        runTest {
            val store = LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                providerLoaderProvider = { fakeProviderLoader },
            )
            val bundle = ZenithSyncBundle(
                timestamp = 1L,
                extensionState = SyncExtensionState(
                    providerPackages = listOf(
                        SyncProviderPackage(
                            providerId = "community-provider",
                            sha256 = "incorrect",
                            modifiedAtMillis = 1L,
                            payloadBase64 = "cGFja2FnZQ==",
                        ),
                    ),
                ),
            )

            val result = store.applyMergedSyncBundle(bundle)

            assertTrue(result is arrow.core.Either.Left)
            assertTrue((result as arrow.core.Either.Left).value is DomainError.Security)
            assertTrue(bookmarkDao.getAllBookmarks().first().isEmpty())
        }

    @Test
    fun applyMergedSyncBundle_rejectsDuplicateProviderPackageIds() =
        runTest {
            val packageEntry = SyncProviderPackage(
                providerId = "duplicate-provider",
                sha256 = "unused",
                modifiedAtMillis = 1L,
                payloadBase64 = "cGFja2FnZQ==",
            )
            val store = LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                providerLoaderProvider = { fakeProviderLoader },
            )

            val result = store.applyMergedSyncBundle(
                ZenithSyncBundle(
                    timestamp = 1L,
                    extensionState = SyncExtensionState(
                        providerPackages = listOf(packageEntry, packageEntry),
                    ),
                ),
            )

            assertTrue(result is arrow.core.Either.Left)
            assertTrue((result as arrow.core.Either.Left).value is DomainError.Parsing)
            assertTrue(bookmarkDao.getAllBookmarks().first().isEmpty())
        }

    @Test
    fun providerPackages_areIncludedAndRestoredFromTheSyncBundle() =
        runTest {
            val packageBytes = "synthetic provider package".encodeToByteArray()
            val packageId = ProviderId("community-provider")
            val checksum = packageBytes.toByteString().sha256().hex()
            val archive = ProviderPackageArchive(
                providerId = packageId,
                sha256 = checksum,
                bytes = packageBytes,
                modifiedAtMillis = 42L,
            )
            fakeProviderLoader.packageArchives += archive
            var restoredProviderId: ProviderId? = null
            fakeProviderLoader.packageInstallResultProvider = { id ->
                restoredProviderId = id
                FakeCatalogProvider(id = id.value)
            }
            val store = LocalSyncBundleStore(
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                providerLoaderProvider = { fakeProviderLoader },
            )

            val bundle = store.buildLocalSyncBundle().getOrNull() ?: error("Bundle creation failed")
            val archivedPackage = bundle.extensionState.providerPackages.single()
            assertEquals(packageId.value, archivedPackage.providerId)
            assertEquals(checksum, archivedPackage.sha256)
            assertEquals(packageBytes.toByteString().base64(), archivedPackage.payloadBase64)

            fakeProviderLoader.packageArchives.clear()
            val installResult = store.applyMergedSyncBundle(bundle)

            assertTrue(installResult is arrow.core.Either.Right)
            assertEquals(packageId, restoredProviderId)

            fakeProviderLoader.packageArchives += archive
            restoredProviderId = null
            val unchangedResult = store.applyMergedSyncBundle(bundle)

            assertTrue(unchangedResult is arrow.core.Either.Right)
            assertEquals(null, restoredProviderId)
        }
}
