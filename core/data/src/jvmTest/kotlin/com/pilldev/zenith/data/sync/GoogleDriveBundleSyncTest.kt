package com.pilldev.zenith.data.sync

import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.local.BookmarkEntity
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.testing.FakeGoogleDriveAuthSession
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
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.toByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GoogleDriveBundleSyncTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val testAppDispatchers = object : AppDispatchers {
        override val main = Dispatchers.Unconfined
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val unconfined = Dispatchers.Unconfined
    }

    private val authSession = FakeGoogleDriveAuthSession()
    private val playerSettings = FakePlayerSettingsRepository()
    private val extensionRepos = FakeExtensionRepoRepository()
    private val codec = DefaultSyncBundleCodec(json)
    private lateinit var authManager: AuthManager
    private lateinit var bookmarkDao: ZenithBookmarkDao
    private lateinit var watchHistoryDao: ZenithWatchHistoryDao
    private lateinit var settingsDao: ZenithSettingsDao
    private lateinit var database: ZenithDatabase

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        bookmarkDao = database.bookmarkDao()
        settingsDao = database.settingsDao()
        watchHistoryDao = database.watchHistoryDao()
        authManager = AuthManager(settingsDao)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun syncBundle_whenRemoteFileDoesNotExist_createsInitialBundleOnDrive() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = "54856",
                    status = "watching",
                    animeJson = """{"id":54856,"name":"Horimiya"}""",
                    timestamp = 1000L,
                ),
            )

            var createdFile = false
            val mockEngine = MockEngine { request ->
                val path = request.url.encodedPath
                if (path.contains("/upload/") && request.method.value == "POST") {
                    createdFile = true
                    respond(content = """{"id": "new_bundle_id"}""", status = HttpStatusCode.OK)
                } else if (path.endsWith("/drive/v3/files")) {
                    respond(
                        content = """{"files": []}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else {
                    respond(content = "{}", status = HttpStatusCode.OK)
                }
            }

            val client = HttpClient(mockEngine)
            val driveManager = GoogleDriveManager(
                authSession = authSession,
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                httpClient = client,
                json = json,
                appDispatchers = testAppDispatchers,
                bundleCodec = codec,
                extensionRepoRepository = extensionRepos,
            )
            driveManager.setPlayerSettingsRepository { playerSettings }
            driveManager.setProviderLoader { FakeProviderLoader() }

            val result = driveManager.syncBundle()
            assertTrue(result is arrow.core.Either.Right)
            assertTrue(createdFile)
            assertTrue(driveManager.getLastSyncTime() > 0L)
        }

    @Test
    fun syncBundle_whenRemoteFileExists_mergesBidirectionallyAndUpdatesDriveAndDb() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    mediaId = "1",
                    status = "watching",
                    animeJson = """{"id":1,"name":"Anime One"}""",
                    timestamp = 1000L,
                ),
            )

            val packageBytes = "provider from Google Drive".encodeToByteArray()
            val packageChecksum = packageBytes.toByteString().sha256().hex()
            val remoteBundle = ZenithSyncBundle(
                timestamp = 2000L,
                library = SyncLibrary(
                    bookmarks = listOf(
                        SyncBookmarkItem(
                            mediaId = "2",
                            status = "completed",
                            animeJson = """{"id":2,"name":"Anime Two"}""",
                            updatedAt = 3000L,
                        ),
                    ),
                ),
                history = listOf(
                    SyncHistoryItem(
                        mediaId = "1",
                        episodeNumber = 1,
                        position = 500_000L,
                        duration = 1400_000L,
                        timestamp = 4000L,
                        isCompleted = false,
                    ),
                ),
                extensionRepositories = listOf("https://repo.remote.org/index.json"),
                extensionState = SyncExtensionState(
                    providerPackages = listOf(
                        SyncProviderPackage(
                            providerId = "community_provider",
                            sha256 = packageChecksum,
                            modifiedAtMillis = 5000L,
                            payloadBase64 = packageBytes.toByteString().base64(),
                        ),
                    ),
                ),
            )
            val remoteCompressedBytes = codec.encode(remoteBundle)

            var uploadedCompressedBytes: ByteArray? = null
            val mockEngine = MockEngine { request ->
                val path = request.url.encodedPath
                if (path.endsWith("/drive/v3/files")) {
                    respond(
                        content = """{"files": [{"id": "remote_bundle_id", "name": "zenith_backup.bundle.gz"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (path.contains("remote_bundle_id") && request.method.value == "GET") {
                    respond(
                        content = remoteCompressedBytes,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/gzip"),
                    )
                } else if (path.contains("remote_bundle_id") && request.method.value == "PATCH") {
                    uploadedCompressedBytes = request.body.toByteArray()
                    respond(content = "{}", status = HttpStatusCode.OK)
                } else {
                    respond(content = "{}", status = HttpStatusCode.OK)
                }
            }

            val client = HttpClient(mockEngine)
            val providerLoader = FakeProviderLoader()
            var installedProviderId: ProviderId? = null
            providerLoader.packageInstallResultProvider = { providerId ->
                installedProviderId = providerId
                FakeCatalogProvider(id = providerId.value)
            }
            val driveManager = GoogleDriveManager(
                authSession = authSession,
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                httpClient = client,
                json = json,
                appDispatchers = testAppDispatchers,
                bundleCodec = codec,
                extensionRepoRepository = extensionRepos,
            )
            driveManager.setPlayerSettingsRepository { playerSettings }
            driveManager.setProviderLoader { providerLoader }

            val result = driveManager.syncBundle()
            assertTrue(result is arrow.core.Either.Right)

            // Verify local DB received remote bookmark
            val localBookmarks = bookmarkDao.getAllBookmarks().first()
            assertEquals(2, localBookmarks.size)
            assertTrue(localBookmarks.any { it.mediaId == "1" })
            assertTrue(localBookmarks.any { it.mediaId == "2" })

            // Verify local extension repo received remote repo
            val repos = extensionRepos.getAllRepositories()
            assertTrue(repos.contains("https://repo.remote.org/index.json"))
            assertEquals(ProviderId("community_provider"), installedProviderId)

            // Verify drive upload received merged bundle
            assertNotNull(uploadedCompressedBytes)
            val uploadedBundleResult = codec.decode(uploadedCompressedBytes ?: error("Uploaded bytes must not be null"))
            assertTrue(uploadedBundleResult is arrow.core.Either.Right)
            val uploadedBundle = (uploadedBundleResult as arrow.core.Either.Right).value
            assertEquals(2, uploadedBundle.library.bookmarks.size)
            assertEquals(1, uploadedBundle.history.size)
            assertEquals(500_000L, uploadedBundle.history.firstOrNull()?.position)
            assertEquals(
                packageChecksum,
                uploadedBundle.extensionState.providerPackages
                    .single()
                    .sha256
            )
        }

    @Test
    fun getRemoteBundle_whenLoggedInAndFileExists_returnsDecodedBundle() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            val remoteBundle = ZenithSyncBundle(
                timestamp = 5555L,
                extensionRepositories = listOf("https://test.repo.org"),
            )
            val remoteCompressedBytes = codec.encode(remoteBundle)

            val mockEngine = MockEngine { request ->
                val path = request.url.encodedPath
                if (path.endsWith("/drive/v3/files")) {
                    respond(
                        content = """{"files": [{"id": "bundle_file_id", "name": "zenith_backup.bundle.gz"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (path.contains("bundle_file_id")) {
                    respond(
                        content = remoteCompressedBytes,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/gzip"),
                    )
                } else {
                    respond(content = "{}", status = HttpStatusCode.OK)
                }
            }

            val client = HttpClient(mockEngine)
            val driveManager = GoogleDriveManager(
                authSession = authSession,
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                httpClient = client,
                json = json,
                appDispatchers = testAppDispatchers,
                bundleCodec = codec,
                extensionRepoRepository = extensionRepos,
            )

            val bundle = driveManager.getRemoteBundle()
            assertNotNull(bundle)
            assertEquals(5555L, bundle?.timestamp)
            assertEquals(listOf("https://test.repo.org"), bundle?.extensionRepositories)
        }

    @Test
    fun getRemoteBundle_whenNotLoggedIn_returnsNull() =
        runTest {
            val client = HttpClient(MockEngine { respond(content = "{}", status = HttpStatusCode.OK) })
            val driveManager = GoogleDriveManager(
                authSession = authSession,
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                httpClient = client,
                json = json,
                appDispatchers = testAppDispatchers,
                bundleCodec = codec,
            )

            val bundle = driveManager.getRemoteBundle()
            assertNull(bundle)
        }

    @Test
    fun syncBundle_syncsAndAppliesThemeSettings() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            val fakeTheme = FakeThemeSettingsDelegate()
            fakeTheme.setThemeMode(ThemeMode.STANDARD)
            fakeTheme.setAmoledMode(false)
            fakeTheme.setBlurEnabled(true)

            val remoteBundle = ZenithSyncBundle(
                timestamp = 5000L,
                appSettings = SyncAppSettings(
                    themeMode = "EXPRESSIVE",
                    isAmoled = true,
                    isBlurEnabled = false,
                    updatedAt = 9999L,
                ),
            )
            val remoteCompressedBytes = codec.encode(remoteBundle)

            val mockEngine = MockEngine { request ->
                val urlStr = request.url.toString()
                if (urlStr.contains("/files?") && urlStr.contains("q=")) {
                    respond(
                        content = """{"files": [{"id": "theme_file_id", "name": "zenith_backup.bundle.gz"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (urlStr.contains("/files/theme_file_id?alt=media")) {
                    respond(
                        content = remoteCompressedBytes,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/gzip"),
                    )
                } else {
                    respond(content = "{}", status = HttpStatusCode.OK)
                }
            }

            val client = HttpClient(mockEngine)
            val driveManager = GoogleDriveManager(
                authSession = authSession,
                authManager = authManager,
                bookmarkDao = bookmarkDao,
                watchHistoryDao = watchHistoryDao,
                settingsDao = settingsDao,
                httpClient = client,
                json = json,
                appDispatchers = testAppDispatchers,
                bundleCodec = codec,
                extensionRepoRepository = extensionRepos,
            )
            driveManager.setThemeSettingsDelegate { fakeTheme }
            driveManager.setProviderLoader { FakeProviderLoader() }

            val success = driveManager.syncBundle()
            assertTrue(success is arrow.core.Either.Right)

            assertEquals(ThemeMode.EXPRESSIVE, fakeTheme.getThemeMode())
            assertTrue(fakeTheme.isAmoledMode())
            assertTrue(!fakeTheme.isBlurEnabled())
        }
}
