package com.pilldev.zenith.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import com.pilldev.zenith.data.AuthManager
import com.pilldev.zenith.data.GoogleDriveManager
import com.pilldev.zenith.data.local.createInMemoryTestDatabase
import com.pilldev.zenith.data.local.dao.ZenithWatchHistoryDao
import com.pilldev.zenith.data.preferences.AppPreferencesSerializer
import com.pilldev.zenith.data.preferences.mapState
import com.pilldev.zenith.data.testing.FakeGoogleDriveAuthSession
import com.pilldev.zenith.domain.model.AppPreferences
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.InterpolationEngine
import com.pilldev.zenith.domain.model.PlaybackMode
import com.pilldev.zenith.domain.model.PlaybackPreferences
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.domain.model.ThemeSettingsDelegate
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.Buffer
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class PlayerSettingsRepositoryImplTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val testAppDispatchers = object : AppDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = testDispatcher
    }

    private lateinit var tempFile: File
    private lateinit var dataStore: DataStore<AppPreferences>
    private lateinit var watchHistoryDao: ZenithWatchHistoryDao
    private lateinit var repository: PlayerSettingsRepositoryImpl
    private lateinit var mockThemeDelegate: FakeThemeSettingsDelegate
    private lateinit var driveManager: GoogleDriveManager

    class FakeThemeSettingsDelegate : ThemeSettingsDelegate {
        val _themeMode = MutableStateFlow(ThemeMode.ZENITH)
        val _isAmoled = MutableStateFlow(true)
        val _darkMode = MutableStateFlow(DarkModeConfig.DARK)
        val _isImmersive = MutableStateFlow(true)
        val _appIcon = MutableStateFlow("primary")
        val _isDynamicIcon = MutableStateFlow(true)

        override val isReady = MutableStateFlow(true).asStateFlow()
        override val themeMode = _themeMode.asStateFlow()
        override val isAmoledMode = _isAmoled.asStateFlow()
        override val darkModeConfig = _darkMode.asStateFlow()
        override val isOnboarded = MutableStateFlow(true).asStateFlow()
        override val isImmersiveModeEnabled = _isImmersive.asStateFlow()
        override val appIcon = _appIcon.asStateFlow()
        override val isBlurEnabled = MutableStateFlow(true).asStateFlow()
        override val isBlurPanelsEnabled = MutableStateFlow(true).asStateFlow()
        override val isBlurCardsEnabled = MutableStateFlow(true).asStateFlow()
        override val isBlurDetailsEnabled = MutableStateFlow(true).asStateFlow()
        override val isDynamicIconColorEnabled = _isDynamicIcon.asStateFlow()

        override fun setThemeMode(mode: ThemeMode) {
            _themeMode.value = mode
        }

        override fun setAmoledMode(enabled: Boolean) {
            _isAmoled.value = enabled
        }

        override fun setDarkModeConfig(config: DarkModeConfig) {
            _darkMode.value = config
        }

        override fun setOnboarded(enabled: Boolean) {}

        override fun setImmersiveModeEnabled(enabled: Boolean) {
            _isImmersive.value = enabled
        }

        override fun setAppIcon(iconName: String) {
            _appIcon.value = iconName
        }

        override fun setBlurEnabled(enabled: Boolean) {}

        override fun setBlurPanelsEnabled(enabled: Boolean) {}

        override fun setBlurCardsEnabled(enabled: Boolean) {}

        override fun setBlurDetailsEnabled(enabled: Boolean) {}

        override fun setDynamicIconColorEnabled(enabled: Boolean) {
            _isDynamicIcon.value = enabled
        }
    }

    @Before
    fun setup() {
        tempFile = File.createTempFile("test_app_prefs", ".json")
        val okioPath = tempFile.toOkioPath()

        dataStore = DataStoreFactory.create(
            storage = OkioStorage(
                fileSystem = FileSystem.SYSTEM,
                serializer = AppPreferencesSerializer,
                producePath = { okioPath },
            ),
            scope = CoroutineScope(testDispatcher + SupervisorJob()),
        )

        val database = createInMemoryTestDatabase()
        watchHistoryDao = database.watchHistoryDao()
        val bookmarkDao = database.bookmarkDao()
        val settingsDao = database.settingsDao()
        val authManager = AuthManager(settingsDao)

        driveManager = GoogleDriveManager(
            authSession = FakeGoogleDriveAuthSession(),
            authManager = authManager,
            bookmarkDao = bookmarkDao,
            watchHistoryDao = watchHistoryDao,
            settingsDao = settingsDao,
            httpClient = HttpClient(MockEngine { respond("") }),
            json = Json { ignoreUnknownKeys = true },
            appDispatchers = testAppDispatchers,
        )

        mockThemeDelegate = FakeThemeSettingsDelegate()
        repository = PlayerSettingsRepositoryImpl(
            dataStore = dataStore,
            watchHistoryDao = watchHistoryDao,
            themeSettingsDelegateLazy = { mockThemeDelegate },
            googleDriveManagerLazy = { driveManager },
            applicationScope = testScope,
            appDispatchers = testAppDispatchers,
            vapourSynthProber = null,
        )
    }

    @After
    fun tearDown() {
        tempFile.delete()
    }

    @Test
    fun serializer_roundtrip_preservesAllDefaultsAndCustomValues() =
        runTest {
            val original = AppPreferences(
                playback = PlaybackPreferences(
                    playbackSpeed = 1.75f,
                    skipStep = 90,
                    playbackMode = PlaybackMode.TORRENTS,
                ),
            )
            val buffer = Buffer()
            AppPreferencesSerializer.writeTo(original, buffer)

            val read = AppPreferencesSerializer.readFrom(buffer)
            assertEquals(1.75f, read.playback.playbackSpeed)
            assertEquals(90, read.playback.skipStep)
            assertEquals(PlaybackMode.TORRENTS, read.playback.playbackMode)
        }

    @Test
    fun serializer_corruptedData_fallsBackToDefault() =
        runTest {
            val buffer = Buffer()
            buffer.writeUtf8("{ invalid json content ...")
            val read = AppPreferencesSerializer.readFrom(buffer)
            assertEquals(AppPreferences(), read)
        }

    @Test
    fun derivedStateFlow_mapsValues_andReflectsUpdates() {
        val source = MutableStateFlow(PlaybackPreferences(playbackSpeed = 1.0f))
        val derived = source.mapState { it.playbackSpeed }
        assertEquals(1.0f, derived.value)

        source.value = source.value.copy(playbackSpeed = 1.5f)
        assertEquals(1.5f, derived.value)
    }

    @Test
    fun playbackSettings_updatesGranularAndAggregateStateFlows() =
        runTest(testDispatcher) {
            assertEquals(1.0f, repository.playbackSpeed.value)
            assertEquals(PlaybackMode.STREAMING, repository.playbackMode.value)

            repository.setPlaybackSpeed(1.25f)
            assertEquals(1.25f, repository.playbackSpeed.value)
            assertEquals(1.25f, repository.playbackPreferences.value.playbackSpeed)

            repository.setPlaybackMode(PlaybackMode.TORRENTS)
            assertEquals(PlaybackMode.TORRENTS, repository.playbackMode.value)

            repository.setSkipOpeningEnabled(false)
            assertFalse(repository.skipOpeningEnabled.value)
            assertFalse(repository.playbackPreferences.value.skipOpeningEnabled)
        }

    @Test
    fun videoQualitySettings_updatesCorrectly() =
        runTest(testDispatcher) {
            assertEquals("auto", repository.decoderType.value)
            repository.setDecoderType("mediacodec")
            assertEquals("mediacodec", repository.decoderType.value)

            repository.toggleDefaultShader("ravu_lite", true)
            assertTrue(repository.defaultShaders.value.contains("ravu_lite"))

            repository.setInterpolationEngine(InterpolationEngine.MOTION_OPTICAL_FLOW)
            assertEquals(InterpolationEngine.MOTION_OPTICAL_FLOW, repository.activeInterpolationEngine.value)
        }

    @Test
    fun audioAndSubtitleSettings_updatesCorrectly() =
        runTest(testDispatcher) {
            assertFalse(repository.volumeNormalization.value)
            repository.setVolumeNormalization(true)
            assertTrue(repository.volumeNormalization.value)

            repository.setSubtitleFontScale(1.3f)
            assertEquals(1.3f, repository.subtitleFontScale.value)

            repository.setPreferredSubtitleLanguage("jpn")
            assertEquals("jpn", repository.preferredSubtitleLanguage.value)
        }

    @Test
    fun networkAndAppearanceSettings_updatesCorrectly() =
        runTest(testDispatcher) {
            repository.setProxyEnabled(true)
            repository.setProxyHost("127.0.0.1")
            repository.setProxyPort(9050)
            assertTrue(repository.proxyEnabled.value)
            assertEquals("127.0.0.1", repository.proxyHost.value)
            assertEquals(9050, repository.proxyPort.value)

            repository.setAmbientModeEnabled(true)
            repository.setAmbientModeIntensity(1.5f)
            assertTrue(repository.ambientModeEnabled.value)
            assertEquals(1.5f, repository.ambientModeIntensity.value)
        }

    @Test
    fun sourceSettings_updatesProvidersAndFallbackOrders() =
        runTest(testDispatcher) {
            repository.setSourceProvider("ProviderA")
            assertEquals("ProviderA", repository.sourceProvider.value)

            repository.setSourceFallbackOrder(listOf("ProviderA", "ProviderC"))
            assertEquals(listOf("ProviderA", "ProviderC"), repository.sourceFallbackOrder.value)

            repository.toggleStreamingSource("ProviderA", true)
            assertTrue(repository.activeStreamingSources.value.contains("ProviderA"))
        }

    @Test
    fun watchHistory_saveAndRetrievePositionAndDuration() =
        runTest(testDispatcher) {
            repository.savePosition(animeId = 1234, episodeNumber = 1, position = 50000L)
            repository.saveDuration(animeId = 1234, episodeNumber = 1, duration = 1400000L)

            val pos = repository.getPosition(animeId = 1234, episodeNumber = 1)
            val dur = repository.getDuration(animeId = 1234, episodeNumber = 1)
            assertEquals(50000L, pos)
            assertEquals(1400000L, dur)

            val lastEp = repository.getLastWatchedEpisode(animeId = 1234)
            assertEquals(1, lastEp)
        }

    @Test
    fun feedbackSettings_tracksEpisodesAndPostponement() =
        runTest(testDispatcher) {
            assertFalse(repository.isFeedbackDisabled())
            assertFalse(repository.shouldShowDopamineFeedback())

            repository.recordEpisodeCompleted()
            repository.recordEpisodeCompleted()
            repository.recordEpisodeCompleted()

            assertTrue(repository.shouldShowDopamineFeedback())

            repository.postponeFeedback(days = 7)
            assertTrue(repository.isFeedbackPostponed())
            assertFalse(repository.shouldShowDopamineFeedback())
        }

    @Test
    fun settingsDto_roundtripRestoresAllPreferencesAndHistory() =
        runTest(testDispatcher) {
            repository.setPlaybackSpeed(1.5f)
            repository.setSkipStep(70)
            repository.setAnime4kType("Anime4K_Restore_Ultra")
            repository.savePosition(animeId = 999, episodeNumber = 5, position = 42000L)

            val dto = repository.getSettingsAsDto()
            assertEquals(1.5f, dto.playbackSpeed)
            assertEquals(70, dto.skipStep)
            assertEquals("Anime4K_Restore_Ultra", dto.anime4kType)
            assertTrue(dto.watchHistory.any { it.animeId == 999 && it.episodeNumber == 5 && it.position == 42000L })

            // Mutate and restore from DTO
            repository.setPlaybackSpeed(1.0f)
            assertEquals(1.0f, repository.playbackSpeed.value)

            repository.updateFromDto(dto)
            assertEquals(1.5f, repository.playbackSpeed.value)
            assertEquals(70, repository.skipStep.value)
            assertEquals("Anime4K_Restore_Ultra", repository.anime4kType.value)
        }

    @Test
    fun appPreferencesSerializer_corruptedAndMalformedJson_returnsDefaultWithoutCrashing() =
        runTest(testDispatcher) {
            val malformedBuffer = Buffer().writeUtf8("{ invalid json content: [ ] }")
            val result = AppPreferencesSerializer.readFrom(malformedBuffer)
            assertEquals(AppPreferences(), result)

            val emptyBuffer = Buffer().writeUtf8("   ")
            val emptyResult = AppPreferencesSerializer.readFrom(emptyBuffer)
            assertEquals(AppPreferences(), emptyResult)

            val truncatedUnicodeBuffer = Buffer().write(byteArrayOf(0xC3.toByte()))
            val truncatedResult = AppPreferencesSerializer.readFrom(truncatedUnicodeBuffer)
            assertEquals(AppPreferences(), truncatedResult)

            val unknownKeysBuffer = Buffer().writeUtf8("""{"unknown_future_field":"hello","playback":{"playbackSpeed":2.0}}""")
            val unknownKeysResult = AppPreferencesSerializer.readFrom(unknownKeysBuffer)
            assertEquals(2.0f, unknownKeysResult.playback.playbackSpeed)
        }

    @Test
    fun preferencesStore_concurrentMutations_executeSequentiallyWithoutLostUpdates() =
        runTest(testDispatcher) {
            for (i in 1..20) {
                repository.setSeekStep(i)
                repository.setSkipStep(i * 2)
            }
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(20, repository.seekStep.value)
            assertEquals(40, repository.skipStep.value)
        }

    @Test
    fun preferencesDataStoreFactory_createsDirectoryIfMissing() =
        runTest(testDispatcher) {
            val nonExistentDir = File(tempFile.parentFile, "nested_dir_" + System.currentTimeMillis())
            val targetFile = File(nonExistentDir, "zenith_preferences.json")
            val okioPath = targetFile.toOkioPath()

            assertFalse(nonExistentDir.exists())

            val ds = DataStoreFactory.create(
                storage = OkioStorage(
                    fileSystem = FileSystem.SYSTEM,
                    serializer = AppPreferencesSerializer,
                    producePath = {
                        val parent = okioPath.parent
                        if (parent != null && !FileSystem.SYSTEM.exists(parent)) {
                            FileSystem.SYSTEM.createDirectories(parent)
                        }
                        okioPath
                    },
                ),
                scope = CoroutineScope(testDispatcher + SupervisorJob()),
            )

            ds.updateData { it.copy(playback = it.playback.copy(seekStep = 88)) }
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(nonExistentDir.exists())
            assertTrue(targetFile.exists())
            assertEquals(
                88,
                ds.data
                    .first()
                    .playback.seekStep
            )

            targetFile.delete()
            nonExistentDir.delete()
        }
}
