package com.pilldev.zenith.data.sync

import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.testing.FakeGoogleDriveAuthSession
import com.pilldev.zenith.domain.model.SyncBookmarkItem
import com.pilldev.zenith.domain.model.SyncLibrary
import com.pilldev.zenith.domain.model.ZenithSyncBundle
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import com.pilldev.zenith.domain.testing.FakeProviderLoader
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GoogleDriveSyncTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val testAppDispatchers = object : AppDispatchers {
        override val main = Dispatchers.Unconfined
        override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined
        override val unconfined = Dispatchers.Unconfined
    }

    private val authSession = FakeGoogleDriveAuthSession()
    private val playerSettings = FakePlayerSettingsRepository()
    private lateinit var authManager: AuthManager
    private lateinit var bookmarkDao: ZenithBookmarkDao
    private lateinit var settingsDao: ZenithSettingsDao
    private lateinit var watchHistoryDao: ZenithWatchHistoryDao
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
    fun checkTimeSync_whenGoogleRespondsWithoutDate_returnsTrue() =
        runTest {
            val mockEngine = MockEngine { _ ->
                respond(content = "", status = HttpStatusCode.OK)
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
            )

            val isSynced = driveManager.checkTimeSync()
            assertTrue(isSynced)
        }

    @Test
    fun syncBookmarks_insertsEntitiesIntoDao() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"
            val codec = DefaultSyncBundleCodec(json)
            val remoteBundleBytes = codec.encode(
                ZenithSyncBundle(
                    timestamp = 123456789L,
                    library = SyncLibrary(
                        bookmarks = listOf(
                            SyncBookmarkItem(
                                mediaId = "54856",
                                status = "watching",
                                animeJson = """{"id":54856,"name":"Horimiya: Piece","russian":"Хоримия: Кусочек"}""",
                                updatedAt = 123456789L,
                            ),
                        ),
                    ),
                ),
            )

            val mockEngine = MockEngine { request ->
                val path = request.url.encodedPath
                if (path.endsWith("/drive/v3/files")) {
                    respond(
                        content = """{"files": [{"id": "bundle_file_id", "name": "zenith_backup.bundle.gz"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (path.contains("bundle_file_id") && request.method.value == "GET") {
                    respond(
                        content = remoteBundleBytes,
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
            )
            driveManager.setProviderLoader { FakeProviderLoader() }

            val synced = driveManager.syncBookmarks()
            assertTrue(synced)
            assertTrue(bookmarkDao.getAllBookmarks().first().any { it.mediaId == "54856" })
        }
}
