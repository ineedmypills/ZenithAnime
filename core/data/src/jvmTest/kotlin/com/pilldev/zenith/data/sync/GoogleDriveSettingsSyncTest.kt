package com.pilldev.zenith.data.sync

import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.local.ZenithDatabase
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithBookmarkDao
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.testing.FakeGoogleDriveAuthSession
import com.pilldev.zenith.domain.model.SettingsDto
import com.pilldev.zenith.domain.model.WatchHistoryDto
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakePlayerSettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GoogleDriveSettingsSyncTest {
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
    private lateinit var watchHistoryDao: ZenithWatchHistoryDao
    private lateinit var settingsDao: ZenithSettingsDao
    private lateinit var database: ZenithDatabase

    @Before
    fun setup() {
        database = createInMemoryTestDatabase()
        bookmarkDao = database.bookmarkDao()
        watchHistoryDao = database.watchHistoryDao()
        settingsDao = database.settingsDao()
        authManager = AuthManager(settingsDao)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun getRemoteSettings_parsesDriveFileCorrectly() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            val sampleDto = createSampleDto(watchHistory = emptyList(), updatedAt = 123456789L)
            val settingsPayload = json.encodeToString(sampleDto)

            val mockEngine = MockEngine { request ->
                val path = request.url.encodedPath
                if (path.endsWith("/drive/v3/files")) {
                    respond(
                        content = """{"files": [{"id": "settings_file_id", "name": "settings.json"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (path.contains("settings_file_id")) {
                    respond(
                        content = settingsPayload,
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
            )
            driveManager.setPlayerSettingsRepository { playerSettings }

            val remoteDto = driveManager.getRemoteSettings()
            assertNotNull(remoteDto)
            assertEquals("ZENITH", remoteDto?.themeMode)
            assertEquals("SkipProviderA", remoteDto?.skipProvider)
        }

    @Test
    fun syncSettings_mergesWatchHistoryGranularly() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            val localHistory = listOf(
                WatchHistoryDto(animeId = 54856, episodeNumber = 1, position = 120_000L, duration = 1400_000L, timestamp = 1000L),
                WatchHistoryDto(animeId = 54856, episodeNumber = 2, position = 300_000L, duration = 1400_000L, timestamp = 5000L),
            )

            val localDto = createSampleDto(watchHistory = localHistory, updatedAt = 2000L)

            val remoteHistory = listOf(
                WatchHistoryDto(animeId = 54856, episodeNumber = 1, position = 600_000L, duration = 1400_000L, timestamp = 4000L),
                WatchHistoryDto(animeId = 54856, episodeNumber = 2, position = 100_000L, duration = 1400_000L, timestamp = 2000L),
            )

            val remoteDto = localDto.copy(
                themeMode = "PURPLE",
                watchHistory = remoteHistory,
                updatedAt = 3000L,
            )

            playerSettings.customSettingsDto = localDto

            var uploadedJson: String? = null
            val mockEngine = MockEngine { request ->
                val path = request.url.encodedPath
                if (path.endsWith("/drive/v3/files")) {
                    respond(
                        content = """{"files": [{"id": "settings_id", "name": "settings.json"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (request.method.value == "GET" && path.contains("settings_id")) {
                    respond(
                        content = json.encodeToString(remoteDto),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                } else if (request.method.value == "PATCH" && path.contains("settings_id")) {
                    uploadedJson = (request.body as? TextContent)?.text
                    respond(content = "{}", status = HttpStatusCode.OK)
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
            )
            driveManager.setPlayerSettingsRepository { playerSettings }

            val syncSuccess = driveManager.syncSettings()
            assertTrue(syncSuccess)

            assertNotNull(uploadedJson)
            val rawJson = uploadedJson ?: error("Expected uploadedJson not to be null")
            val uploadedDto = json.decodeFromString<SettingsDto>(rawJson)
            val ep1 = uploadedDto.watchHistory.find { it.episodeNumber == 1 }
            val ep2 = uploadedDto.watchHistory.find { it.episodeNumber == 2 }
            assertEquals(600_000L, ep1?.position)
            assertEquals(300_000L, ep2?.position)
        }

    @Test
    fun uploadSettings_whenCancelled_rethrowsCancellationException() =
        runTest {
            authManager.saveGoogleTokens("mock_access_token", "mock_refresh_token")
            authSession.validAccessToken = "mock_access_token"

            val mockEngine = MockEngine { _ ->
                throw kotlinx.coroutines.CancellationException("Test cancellation")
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

            kotlin.test.assertFailsWith<kotlinx.coroutines.CancellationException> {
                driveManager.uploadSettings(createSampleDto(emptyList(), 12345L))
            }
        }

    private fun createSampleDto(
        watchHistory: List<WatchHistoryDto>,
        updatedAt: Long
    ): SettingsDto =
        SettingsDto(
            themeMode = "ZENITH",
            amoledMode = true,
            darkModeConfig = "DARK",
            immersiveMode = true,
            playbackMode = "STREAMING",
            skipType = "AUTO",
            skipProvider = "SkipProviderA",
            skipStep = 85,
            seekStep = 10,
            skipOpeningEnabled = true,
            skipEndingEnabled = true,
            posterProvider = "Catalog",
            sourceProvider = "ProviderA",
            activeStreamingSources = setOf("ProviderA"),
            filterGarbagePlayers = false,
            userAgent = "",
            isLegalAccepted = true,
            maxRating = "R",
            showHentai = false,
            isAdultConfirmed = true,
            playerHorizontalOnly = false,
            gestureBrightnessEnabled = true,
            gestureVolumeEnabled = true,
            gestureSeekEnabled = true,
            showSkipSegmentsOnTimeline = true,
            playbackSpeed = 1.0f,
            proxyEnabled = false,
            proxyHost = "",
            proxyPort = 0,
            proxyUsername = "",
            proxyPassword = "",
            proxyType = "HTTP",
            activeTorrentSources = emptySet(),
            maxCacheSize = 512,
            watchHistory = watchHistory,
            updatedAt = updatedAt,
        )
}
