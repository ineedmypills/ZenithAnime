package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.CatalogContentPolicy
import com.pilldev.zenith.provider.model.CatalogRatingTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OptionCompatibilityValidatorMatrixTest {
    @Test
    fun evaluateAllCoversEveryAppOptionId() {
        val result =
            OptionCompatibilityValidator.evaluateAll(
                capabilities = DeviceCapabilities.defaultAndroidPhone(),
                providers = ProviderAvailability(
                    hasCatalog = true,
                    hasVideo = true,
                    hasStreaming = true,
                    hasSkipTimings = true,
                ),
                input = OptionCompatibilityInput(),
            )
        assertEquals(AppOptionId.entries.toSet(), result.keys)
    }

    @Test
    fun tier0HiddenRulesOnDesktopAndAndroidTvAndFeaturelessAndroid() {
        val desktop = DeviceCapabilities.defaultDesktop()
        val tv = DeviceCapabilities.defaultAndroidTv()
        val noTouchPhone = DeviceCapabilities.defaultAndroidPhone().copy(
            hasTouchscreen = false,
            hasVibrator = false,
            supportsPip = false,
        )

        // Android / TV hide VapourSynth
        assertIs<OptionAvailability.Hidden>(
            OptionCompatibilityValidator.evaluate(
                AppOptionId.INTERPOLATION_VAPOURSYNTH,
                DeviceCapabilities.defaultAndroidPhone(),
                ProviderAvailability.NONE,
                OptionCompatibilityInput(),
            ),
        )
        assertIs<OptionAvailability.Hidden>(
            OptionCompatibilityValidator.evaluate(
                AppOptionId.INTERPOLATION_VAPOURSYNTH,
                tv,
                ProviderAvailability.NONE,
                OptionCompatibilityInput(),
            ),
        )

        // Desktop hides notifications, haptics, autoPip, horizontalOnly, touch gestures, appIcon
        listOf(
            AppOptionId.NOTIFICATIONS_SECTION,
            AppOptionId.NOTIFICATION_CHANNELS,
            AppOptionId.HAPTIC_FEEDBACK,
            AppOptionId.AUTO_PIP,
            AppOptionId.PLAYER_HORIZONTAL_ONLY,
            AppOptionId.GESTURE_BRIGHTNESS,
            AppOptionId.GESTURE_VOLUME,
            AppOptionId.GESTURE_SEEK_DOUBLE_TAP,
            AppOptionId.GESTURE_SEEK_DRAG,
            AppOptionId.GESTURE_HOLD_REQUIRED,
            AppOptionId.APP_ICON,
        ).forEach { id ->
            assertIs<OptionAvailability.Hidden>(
                OptionCompatibilityValidator.evaluate(id, desktop, ProviderAvailability.NONE, OptionCompatibilityInput()),
                "Expected $id to be Hidden on Desktop",
            )
        }

        // Android TV hides touch gestures, horizontalOnly, haptics, appIcon, autoPip
        listOf(
            AppOptionId.HAPTIC_FEEDBACK,
            AppOptionId.AUTO_PIP,
            AppOptionId.PLAYER_HORIZONTAL_ONLY,
            AppOptionId.GESTURE_BRIGHTNESS,
            AppOptionId.APP_ICON,
        ).forEach { id ->
            assertIs<OptionAvailability.Hidden>(
                OptionCompatibilityValidator.evaluate(id, tv, ProviderAvailability.NONE, OptionCompatibilityInput()),
                "Expected $id to be Hidden on Android TV",
            )
        }

        // Featureless Android hides touchscreen gestures, haptics, autoPip
        assertIs<OptionAvailability.Hidden>(
            OptionCompatibilityValidator.evaluate(
                AppOptionId.GESTURE_BRIGHTNESS,
                noTouchPhone,
                ProviderAvailability.NONE,
                OptionCompatibilityInput(),
            ),
        )
        assertIs<OptionAvailability.Hidden>(
            OptionCompatibilityValidator.evaluate(
                AppOptionId.HAPTIC_FEEDBACK,
                noTouchPhone,
                ProviderAvailability.NONE,
                OptionCompatibilityInput(),
            ),
        )
        assertIs<OptionAvailability.Hidden>(
            OptionCompatibilityValidator.evaluate(
                AppOptionId.AUTO_PIP,
                noTouchPhone,
                ProviderAvailability.NONE,
                OptionCompatibilityInput(),
            ),
        )
    }

    @Test
    fun appearanceRulesAndSoftFallbackPreserveStoredValues() {
        val android10 = DeviceCapabilities.defaultAndroidPhone(sdkInt = 29).copy(isPowerSaveMode = true)
        val input = OptionCompatibilityInput(
            themeMode = ThemeMode.EXPRESSIVE,
            darkModeConfig = DarkModeConfig.LIGHT,
            systemDarkTheme = false,
            isAmoledEnabled = true,
            isImmersiveEnabled = true,
            isBlurEnabled = true,
        )

        val expressive = OptionCompatibilityValidator.evaluate(
            AppOptionId.THEME_EXPRESSIVE,
            android10,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Blocked>(expressive)
        assertIs<OptionBlockReason.RequiresAndroidApi>(expressive.reason)
        assertNull(expressive.resolution)

        val amoled = OptionCompatibilityValidator.evaluate(
            AppOptionId.AMOLED_DARK,
            android10,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Blocked>(amoled)
        assertEquals(OptionResolution.EnableDarkTheme, amoled.resolution)
        assertTrue(amoled.isTemporaryFallback)

        val immersive = OptionCompatibilityValidator.evaluate(
            AppOptionId.IMMERSIVE_THEME,
            android10,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Blocked>(immersive)
        assertEquals(OptionBlockReason.PowerSaveModeActive, immersive.reason)
        assertNull(immersive.resolution)

        val blur = OptionCompatibilityValidator.evaluate(
            AppOptionId.BLUR_GLASS,
            android10,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Blocked>(blur)
        assertNull(blur.resolution)

        val effective = OptionCompatibilityValidator.computeEffectiveSettings(
            android10,
            ProviderAvailability.NONE,
            input,
        )
        assertEquals(ThemeMode.STANDARD, effective.effectiveThemeMode)
        assertFalse(effective.effectiveAmoled)
        assertFalse(effective.effectiveImmersive)
        assertFalse(effective.effectiveBlur)

        // Auto-restore when constraints clear (Android 14, dark theme, no power save)
        val restored = OptionCompatibilityValidator.computeEffectiveSettings(
            DeviceCapabilities.defaultAndroidPhone(sdkInt = 34),
            ProviderAvailability.NONE,
            input.copy(darkModeConfig = DarkModeConfig.DARK),
        )
        assertEquals(ThemeMode.EXPRESSIVE, restored.effectiveThemeMode)
        assertTrue(restored.effectiveAmoled)
        assertTrue(restored.effectiveImmersive)
        assertTrue(restored.effectiveBlur)
    }

    @Test
    fun desktopExpressiveBlocksOnlyWhenSystemAccentUnavailable() {
        val withAccent = DeviceCapabilities.defaultDesktop(supportsSystemDynamicColor = true)
        val withoutAccent = DeviceCapabilities.defaultDesktop(supportsSystemDynamicColor = false)

        assertIs<OptionAvailability.Available>(
            OptionCompatibilityValidator.evaluate(
                AppOptionId.THEME_EXPRESSIVE,
                withAccent,
                ProviderAvailability.NONE,
                OptionCompatibilityInput(),
            ),
        )
        val blocked = OptionCompatibilityValidator.evaluate(
            AppOptionId.THEME_EXPRESSIVE,
            withoutAccent,
            ProviderAvailability.NONE,
            OptionCompatibilityInput(),
        )
        assertIs<OptionAvailability.Blocked>(blocked)
        assertEquals(OptionBlockReason.DesktopAccentUnavailable, blocked.reason)
    }

    @Test
    fun playerHwdecGpuNextVulkanMpvAndSkipConflicts() {
        val directHwdecInput = OptionCompatibilityInput(
            hwdec = "mediacodec",
            videoRenderer = "gpu-next",
            skipOpeningMode = "smart",
            showSkipSegmentsOnTimeline = true,
            gestureBrightness = false,
            gestureVolume = false,
            gestureSeekDoubleTap = false,
            gestureSeekDrag = false,
            gestureHoldRequired = true,
        )
        val phone = DeviceCapabilities.defaultAndroidPhone()

        val postProc = OptionCompatibilityValidator.evaluate(
            AppOptionId.HWDEC_POST_PROCESSING,
            phone,
            ProviderAvailability.NONE,
            directHwdecInput,
        )
        assertIs<OptionAvailability.Blocked>(postProc)
        assertEquals(OptionResolution.SwitchHwdecCopy, postProc.resolution)

        val sharpnessWithCopyAndGpuNext = OptionCompatibilityValidator.evaluate(
            AppOptionId.SHARPNESS_SLIDER,
            phone,
            ProviderAvailability.NONE,
            directHwdecInput.copy(hwdec = "mediacodec-copy"),
        )
        assertIs<OptionAvailability.Blocked>(sharpnessWithCopyAndGpuNext)
        assertEquals(OptionResolution.SwitchRendererGpu, sharpnessWithCopyAndGpuNext.resolution)

        val smartSkip = OptionCompatibilityValidator.evaluate(
            AppOptionId.SKIP_OPENING_SMART,
            phone,
            ProviderAvailability(hasSkipTimings = false),
            directHwdecInput,
        )
        assertIs<OptionAvailability.Blocked>(smartSkip)
        assertEquals(OptionResolution.OpenProvidersCatalog, smartSkip.resolution)

        val hold = OptionCompatibilityValidator.evaluate(
            AppOptionId.GESTURE_HOLD_REQUIRED,
            phone,
            ProviderAvailability.NONE,
            directHwdecInput,
        )
        assertIs<OptionAvailability.Blocked>(hold)
        assertEquals(OptionResolution.EnableAnySwipeGesture, hold.resolution)

        val noMpvDesktop = DeviceCapabilities.defaultDesktop(hasMpvEngine = false, hasVapourSynth = false)
        val mpvSection = OptionCompatibilityValidator.evaluate(
            AppOptionId.MPV_ENGINE_SECTION,
            noMpvDesktop,
            ProviderAvailability.NONE,
            OptionCompatibilityInput(),
        )
        assertIs<OptionAvailability.Blocked>(mpvSection)
        assertEquals(OptionBlockReason.MpvEngineMissing, mpvSection.reason)

        val softVulkan = DeviceCapabilities.defaultDesktop().copy(vulkanSoftwareRenderer = true)
        val shaders = OptionCompatibilityValidator.evaluate(
            AppOptionId.ANIME4K_SHADERS,
            softVulkan,
            ProviderAvailability.NONE,
            OptionCompatibilityInput(),
        )
        assertIs<OptionAvailability.Blocked>(shaders)
        assertEquals(OptionBlockReason.VulkanSoftwareOnly, shaders.reason)
    }

    @Test
    fun tier2AdvisoriesAndLowDiskDownloadBlocking() {
        val stressedPhone = DeviceCapabilities.defaultAndroidPhone().copy(
            thermalHeadroomScore = 0.85f,
            isLowRamDevice = true,
            isMeteredNetwork = true,
            availableDiskBytes = 200L * 1024L * 1024L,
            windowWidthDp = 360,
            windowHeightDp = 780,
        )
        val input = OptionCompatibilityInput(
            ambientAnamorphicEnabled = true,
            subtitleScale = 2.0f,
        )

        val shaders = OptionCompatibilityValidator.evaluate(
            AppOptionId.ANIME4K_SHADERS,
            stressedPhone,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Available>(shaders)
        assertTrue(shaders.advisories.any { it.reason == OptionBlockReason.ThermalThrottling })
        assertTrue(shaders.advisories.any { it.reason == OptionBlockReason.LowRamDevice })

        val subtitles = OptionCompatibilityValidator.evaluate(
            AppOptionId.SUBTITLE_SCALE,
            stressedPhone,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Available>(subtitles)
        assertEquals(OptionResolution.ReduceSubtitleScale, subtitles.advisories.single().resolution)

        val download = OptionCompatibilityValidator.evaluate(
            AppOptionId.DOWNLOAD_START,
            stressedPhone,
            ProviderAvailability.NONE,
            input,
        )
        assertIs<OptionAvailability.Blocked>(download)
        assertEquals(OptionResolution.OpenMemoryManagement, download.resolution)
    }

    @Test
    fun catalogContentPolicyGatesRatingAndAdultToggle() {
        val shikimoriScraping = OptionCompatibilityInput(
            activeCatalogProviderId = "shikimori",
            activeCatalogIsScraping = true,
            catalogContentPolicy = CatalogContentPolicy(
                supportsAgeRating = false,
                supportsAdultToggle = false,
                unsupportedReason = "Scraping mode",
            ),
        )
        val blockedRating = OptionCompatibilityValidator.evaluate(
            AppOptionId.CATALOG_AGE_RATING,
            DeviceCapabilities.defaultAndroidPhone(),
            ProviderAvailability(hasCatalog = true),
            shikimoriScraping,
        )
        assertIs<OptionAvailability.Blocked>(blockedRating)
        assertEquals(OptionResolution.SwitchProviderApiMode("shikimori"), blockedRating.resolution)

        val shikimoriApiPg13 = OptionCompatibilityInput(
            maxRating = "pg_13",
            showHentai = true,
            catalogContentPolicy = CatalogContentPolicy(
                supportsAgeRating = true,
                ratingTiers = listOf(
                    CatalogRatingTier("pg_13", "PG-13", allowsAdultToggle = false),
                    CatalogRatingTier("r_plus", "R+", allowsAdultToggle = true),
                ),
                supportsAdultToggle = true,
            ),
        )
        val effectivePg13 = OptionCompatibilityValidator.computeEffectiveSettings(
            DeviceCapabilities.defaultAndroidPhone(),
            ProviderAvailability(hasCatalog = true),
            shikimoriApiPg13,
        )
        assertFalse(effectivePg13.effectiveShowHentai)

        val effectiveRPlus = OptionCompatibilityValidator.computeEffectiveSettings(
            DeviceCapabilities.defaultAndroidPhone(),
            ProviderAvailability(hasCatalog = true),
            shikimoriApiPg13.copy(maxRating = "r_plus"),
        )
        assertTrue(effectiveRPlus.effectiveShowHentai)
    }
}
