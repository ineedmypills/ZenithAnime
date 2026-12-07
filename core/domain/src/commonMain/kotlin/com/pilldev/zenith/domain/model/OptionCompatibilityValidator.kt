package com.pilldev.zenith.domain.model

import com.pilldev.zenith.provider.model.CatalogContentPolicy

/**
 * Evaluates three-tier compatibility (Hidden, Blocked, Available + Advisories) and runtime
 * soft-fallback values for all user-facing options across Android, Android TV, and Desktop.
 */
public object OptionCompatibilityValidator {
    public fun evaluateAll(
        capabilities: DeviceCapabilities,
        providers: ProviderAvailability,
        input: OptionCompatibilityInput,
        channelId: String? = null,
    ): Map<AppOptionId, OptionAvailability> =
        AppOptionId.entries.associateWith { optionId ->
            evaluate(optionId, capabilities, providers, input, channelId)
        }

    public fun evaluate(
        optionId: AppOptionId,
        capabilities: DeviceCapabilities,
        providers: ProviderAvailability,
        input: OptionCompatibilityInput,
        channelId: String? = null,
    ): OptionAvailability {
        val effective = computeEffectiveSettings(capabilities, providers, input)
        return when (optionId) {
            AppOptionId.THEME_EXPRESSIVE -> evaluateExpressive(capabilities)
            AppOptionId.AMOLED_DARK -> evaluateAmoled(input)
            AppOptionId.IMMERSIVE_THEME -> evaluateImmersive(capabilities)
            AppOptionId.BLUR_GLASS -> evaluateBlur(capabilities)
            AppOptionId.APP_ICON -> evaluateAppIcon(capabilities)
            AppOptionId.MPV_ENGINE_SECTION -> evaluateMpvSection(capabilities)
            AppOptionId.HWDEC_POST_PROCESSING -> evaluateHwdecPostProcessing(capabilities, input)
            AppOptionId.SHARPNESS_SLIDER -> evaluateSharpness(capabilities, input)
            AppOptionId.ANIME4K_SHADERS -> evaluateShaderOption(capabilities, input)
            AppOptionId.INTERPOLATION_VAPOURSYNTH -> evaluateVapourSynth(capabilities)
            AppOptionId.INTERPOLATION_SHADERS -> evaluateShaderOption(capabilities, input)
            AppOptionId.SKIP_OPENING_SMART -> evaluateSmartSkip(providers)
            AppOptionId.SHOW_SKIP_SEGMENTS_TIMELINE -> evaluateSkipTimeline(providers, effective)
            AppOptionId.AUTO_PIP -> evaluateAutoPip(capabilities)
            AppOptionId.PLAYER_HORIZONTAL_ONLY -> evaluatePlayerHorizontalOnly(capabilities)
            AppOptionId.PRELOAD_NEXT_EPISODE -> evaluatePreloadNext(capabilities)
            AppOptionId.GESTURE_BRIGHTNESS,
            AppOptionId.GESTURE_VOLUME,
            AppOptionId.GESTURE_SEEK_DOUBLE_TAP,
            AppOptionId.GESTURE_SEEK_DRAG,
            -> evaluateTouchGesture(capabilities)
            AppOptionId.GESTURE_HOLD_REQUIRED -> evaluateGestureHoldRequired(capabilities, input)
            AppOptionId.HAPTIC_FEEDBACK -> evaluateHaptics(capabilities)
            AppOptionId.NOTIFICATIONS_SECTION -> evaluateNotificationsSection(capabilities)
            AppOptionId.NOTIFICATION_CHANNELS -> evaluateNotificationChannels(capabilities, channelId)
            AppOptionId.GOOGLE_DRIVE_SYNC -> evaluateOfflineSensitive(capabilities, isTemporaryFallback = true)
            AppOptionId.STREAMING_PLAYBACK -> evaluateStreaming(capabilities, providers)
            AppOptionId.TORRENT_PLAYBACK -> evaluateTorrents(capabilities, providers)
            AppOptionId.DOWNLOAD_START -> evaluateDownloadStart(capabilities)
            AppOptionId.CATALOG_AGE_RATING -> evaluateCatalogAgeRating(input)
            AppOptionId.CATALOG_ADULT_TOGGLE -> evaluateCatalogAdultToggle(input)
            AppOptionId.AMBIENT_ANAMORPHIC -> evaluateAmbientAnamorphic(capabilities, input)
            AppOptionId.SUBTITLE_SCALE -> evaluateSubtitleScale(capabilities, input)
        }
    }

    public fun computeEffectiveSettings(
        capabilities: DeviceCapabilities,
        providers: ProviderAvailability,
        input: OptionCompatibilityInput,
    ): EffectiveAppSettings {
        val expressiveAllowed = evaluateExpressive(capabilities) is OptionAvailability.Available
        val isDarkActive = when (input.darkModeConfig) {
            DarkModeConfig.DARK -> true
            DarkModeConfig.LIGHT -> false
            DarkModeConfig.SYSTEM -> input.systemDarkTheme
        }
        val blurAllowed = evaluateBlur(capabilities) is OptionAvailability.Available
        val postProcessingAllowed = evaluateHwdecPostProcessing(capabilities, input) is OptionAvailability.Available
        val sharpnessAllowed = evaluateSharpness(capabilities, input) is OptionAvailability.Available
        val smartSkipAllowed = providers.hasSkipTimings
        val effectiveSkipMode = if (input.skipOpeningMode == "smart" && !smartSkipAllowed) {
            "fixed"
        } else {
            input.skipOpeningMode
        }
        val policy = input.catalogContentPolicy
        val adultAllowedByRating = if (policy?.supportsAgeRating == true) {
            policy.ratingTiers.firstOrNull { it.id == input.maxRating }?.allowsAdultToggle
                ?: (input.maxRating == "r_plus")
        } else {
            policy?.supportsAdultToggle ?: true
        }

        return EffectiveAppSettings(
            effectiveThemeMode = if (input.themeMode == ThemeMode.EXPRESSIVE && !expressiveAllowed) {
                ThemeMode.STANDARD
            } else {
                input.themeMode
            },
            effectiveAmoled = input.isAmoledEnabled && isDarkActive,
            effectiveImmersive = input.isImmersiveEnabled && !capabilities.isPowerSaveMode,
            effectiveBlur = input.isBlurEnabled && blurAllowed,
            effectiveDebanding = input.debanding && postProcessingAllowed,
            effectiveSharpness = if (sharpnessAllowed) input.sharpnessVal else 0f,
            effectiveSkipOpeningMode = effectiveSkipMode,
            effectiveShowSkipTimeline = input.showSkipSegmentsOnTimeline && effectiveSkipMode != "fixed",
            effectivePreloadNextEpisode = input.preloadNextEpisode && !capabilities.isOffline,
            effectiveAutoPip = input.autoPipEnabled && capabilities.platform != AppPlatform.Desktop && capabilities.supportsPip,
            effectiveHapticFeedback = input.hapticFeedbackEnabled &&
                capabilities.platform == AppPlatform.Android &&
                capabilities.hasVibrator,
            effectiveShowHentai = input.showHentai && adultAllowedByRating,
        )
    }

    private fun evaluateExpressive(capabilities: DeviceCapabilities): OptionAvailability =
        when (capabilities.platform) {
            AppPlatform.Desktop -> if (capabilities.supportsSystemDynamicColor) {
                OptionAvailability.Available()
            } else {
                OptionAvailability.Blocked(
                    reason = OptionBlockReason.DesktopAccentUnavailable,
                    isTemporaryFallback = true,
                )
            }
            AppPlatform.Android, AppPlatform.AndroidTV -> if (capabilities.osSdkInt >= 31) {
                OptionAvailability.Available()
            } else {
                OptionAvailability.Blocked(
                    reason = OptionBlockReason.RequiresAndroidApi(31),
                    isTemporaryFallback = true,
                )
            }
        }

    private fun evaluateAmoled(input: OptionCompatibilityInput): OptionAvailability {
        val isDarkActive = when (input.darkModeConfig) {
            DarkModeConfig.DARK -> true
            DarkModeConfig.LIGHT -> false
            DarkModeConfig.SYSTEM -> input.systemDarkTheme
        }
        return if (isDarkActive) {
            OptionAvailability.Available()
        } else {
            OptionAvailability.Blocked(
                reason = OptionBlockReason.RequiresDarkTheme,
                resolution = OptionResolution.EnableDarkTheme,
                isTemporaryFallback = true,
            )
        }
    }

    private fun evaluateImmersive(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.isPowerSaveMode) {
            OptionAvailability.Blocked(
                reason = OptionBlockReason.PowerSaveModeActive,
                isTemporaryFallback = true,
            )
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateBlur(capabilities: DeviceCapabilities): OptionAvailability {
        if (capabilities.platform != AppPlatform.Desktop && capabilities.osSdkInt < 31) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.RequiresAndroidApi(31),
                isTemporaryFallback = true,
            )
        }
        if (capabilities.isPowerSaveMode) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.PowerSaveModeActive,
                isTemporaryFallback = true,
            )
        }
        return OptionAvailability.Available()
    }

    private fun evaluateAppIcon(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform == AppPlatform.AndroidTV || !capabilities.supportsLauncherIconSwitch) {
            OptionAvailability.Hidden
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateMpvSection(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform == AppPlatform.Desktop && !capabilities.hasMpvEngine) {
            OptionAvailability.Blocked(reason = OptionBlockReason.MpvEngineMissing)
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateHwdecPostProcessing(
        capabilities: DeviceCapabilities,
        input: OptionCompatibilityInput,
    ): OptionAvailability {
        if (capabilities.platform == AppPlatform.Desktop && !capabilities.hasMpvEngine) {
            return OptionAvailability.Blocked(reason = OptionBlockReason.MpvEngineMissing)
        }
        if (capabilities.platform != AppPlatform.Desktop && input.hwdec == "mediacodec") {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.DirectHwdecActive,
                resolution = OptionResolution.SwitchHwdecCopy,
                isTemporaryFallback = true,
            )
        }
        return OptionAvailability.Available()
    }

    private fun evaluateSharpness(
        capabilities: DeviceCapabilities,
        input: OptionCompatibilityInput,
    ): OptionAvailability {
        val hwdecResult = evaluateHwdecPostProcessing(capabilities, input)
        if (hwdecResult is OptionAvailability.Blocked) return hwdecResult
        if (input.videoRenderer == "gpu-next") {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.GpuNextRendererActive,
                resolution = OptionResolution.SwitchRendererGpu,
                isTemporaryFallback = true,
            )
        }
        return OptionAvailability.Available()
    }

    private fun evaluateShaderOption(
        capabilities: DeviceCapabilities,
        input: OptionCompatibilityInput,
    ): OptionAvailability {
        val hwdecResult = evaluateHwdecPostProcessing(capabilities, input)
        if (hwdecResult is OptionAvailability.Blocked) return hwdecResult
        if (!capabilities.hasVulkanHardware) {
            return OptionAvailability.Blocked(reason = OptionBlockReason.VulkanHardwareMissing)
        }
        if (capabilities.vulkanSoftwareRenderer) {
            return OptionAvailability.Blocked(reason = OptionBlockReason.VulkanSoftwareOnly)
        }
        val advisories = buildList {
            if (capabilities.isThermalThrottled) add(OptionAdvisory(OptionBlockReason.ThermalThrottling))
            if (capabilities.isLowRamDevice) add(OptionAdvisory(OptionBlockReason.LowRamDevice))
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateVapourSynth(capabilities: DeviceCapabilities): OptionAvailability {
        if (capabilities.platform != AppPlatform.Desktop) {
            return OptionAvailability.Hidden
        }
        if (!capabilities.hasMpvEngine) {
            return OptionAvailability.Blocked(reason = OptionBlockReason.MpvEngineMissing)
        }
        if (!capabilities.hasVapourSynth) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.VapourSynthMissing(capabilities.vapourSynthMissingDetail),
            )
        }
        val advisories = buildList {
            if (capabilities.isThermalThrottled) add(OptionAdvisory(OptionBlockReason.ThermalThrottling))
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateSmartSkip(providers: ProviderAvailability): OptionAvailability =
        if (providers.hasSkipTimings) {
            OptionAvailability.Available()
        } else {
            OptionAvailability.Blocked(
                reason = OptionBlockReason.MissingSkipTimingsProvider,
                resolution = OptionResolution.OpenProvidersCatalog,
                isTemporaryFallback = true,
            )
        }

    private fun evaluateSkipTimeline(
        providers: ProviderAvailability,
        effective: EffectiveAppSettings,
    ): OptionAvailability =
        if (effective.effectiveSkipOpeningMode == "fixed") {
            OptionAvailability.Blocked(
                reason = OptionBlockReason.FixedSkipModeActive,
                resolution = if (providers.hasSkipTimings) {
                    OptionResolution.SwitchSkipModeSmart
                } else {
                    OptionResolution.OpenProvidersCatalog
                },
                isTemporaryFallback = true,
            )
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateAutoPip(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform == AppPlatform.Desktop || !capabilities.supportsPip) {
            OptionAvailability.Hidden
        } else {
            OptionAvailability.Available()
        }

    private fun evaluatePlayerHorizontalOnly(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform == AppPlatform.Desktop || capabilities.platform == AppPlatform.AndroidTV) {
            OptionAvailability.Hidden
        } else {
            OptionAvailability.Available()
        }

    private fun evaluatePreloadNext(capabilities: DeviceCapabilities): OptionAvailability {
        if (capabilities.isOffline) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.OfflineActive,
                resolution = if (capabilities.isOfflineModeUserEnabled) OptionResolution.DisableOfflineMode else null,
                isTemporaryFallback = true,
            )
        }
        val advisories = buildList {
            if (capabilities.isMeteredNetwork) add(OptionAdvisory(OptionBlockReason.MeteredNetwork))
            if (capabilities.isLowDiskSpace) {
                add(OptionAdvisory(OptionBlockReason.LowDiskSpace, OptionResolution.OpenMemoryManagement))
            }
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateTouchGesture(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform != AppPlatform.Android || !capabilities.hasTouchscreen) {
            OptionAvailability.Hidden
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateGestureHoldRequired(
        capabilities: DeviceCapabilities,
        input: OptionCompatibilityInput,
    ): OptionAvailability {
        if (capabilities.platform != AppPlatform.Android || !capabilities.hasTouchscreen) {
            return OptionAvailability.Hidden
        }
        val anySwipeEnabled =
            input.gestureBrightness || input.gestureVolume || input.gestureSeekDoubleTap || input.gestureSeekDrag
        return if (anySwipeEnabled) {
            OptionAvailability.Available()
        } else {
            OptionAvailability.Blocked(
                reason = OptionBlockReason.NoSwipeGesturesEnabled,
                resolution = OptionResolution.EnableAnySwipeGesture,
            )
        }
    }

    private fun evaluateHaptics(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform != AppPlatform.Android || !capabilities.hasVibrator) {
            OptionAvailability.Hidden
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateNotificationsSection(capabilities: DeviceCapabilities): OptionAvailability =
        if (capabilities.platform == AppPlatform.Desktop) {
            OptionAvailability.Hidden
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateNotificationChannels(
        capabilities: DeviceCapabilities,
        channelId: String?,
    ): OptionAvailability {
        if (capabilities.platform == AppPlatform.Desktop) {
            return OptionAvailability.Hidden
        }
        if (!capabilities.notificationsGranted) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.NotificationPermissionDenied,
                resolution = OptionResolution.RequestNotificationPermission,
            )
        }
        if (channelId != null && channelId in capabilities.blockedNotificationChannels) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.NotificationChannelBlocked(channelId),
                resolution = OptionResolution.OpenSystemNotificationSettings,
            )
        }
        return OptionAvailability.Available()
    }

    private fun evaluateOfflineSensitive(
        capabilities: DeviceCapabilities,
        isTemporaryFallback: Boolean,
    ): OptionAvailability =
        if (capabilities.isOffline) {
            OptionAvailability.Blocked(
                reason = OptionBlockReason.OfflineActive,
                resolution = if (capabilities.isOfflineModeUserEnabled) OptionResolution.DisableOfflineMode else null,
                isTemporaryFallback = isTemporaryFallback,
            )
        } else {
            OptionAvailability.Available()
        }

    private fun evaluateStreaming(
        capabilities: DeviceCapabilities,
        providers: ProviderAvailability,
    ): OptionAvailability {
        if (capabilities.isOffline) {
            return evaluateOfflineSensitive(capabilities, isTemporaryFallback = true)
        }
        if (!providers.hasStreaming && !providers.hasBalancer) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.MissingStreamingProvider,
                resolution = OptionResolution.OpenProvidersCatalog,
            )
        }
        val advisories = buildList {
            if (capabilities.isMeteredNetwork) add(OptionAdvisory(OptionBlockReason.MeteredNetwork))
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateTorrents(
        capabilities: DeviceCapabilities,
        providers: ProviderAvailability,
    ): OptionAvailability {
        if (capabilities.isOffline) {
            return evaluateOfflineSensitive(capabilities, isTemporaryFallback = true)
        }
        if (!providers.hasTorrents) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.MissingTorrentProvider,
                resolution = OptionResolution.OpenProvidersCatalog,
            )
        }
        if (capabilities.isLowDiskSpace) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.LowDiskSpace,
                resolution = OptionResolution.OpenMemoryManagement,
            )
        }
        val advisories = buildList {
            if (capabilities.isMeteredNetwork) add(OptionAdvisory(OptionBlockReason.MeteredNetwork))
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateDownloadStart(capabilities: DeviceCapabilities): OptionAvailability {
        if (capabilities.isOffline) {
            return evaluateOfflineSensitive(capabilities, isTemporaryFallback = false)
        }
        if (capabilities.isLowDiskSpace) {
            return OptionAvailability.Blocked(
                reason = OptionBlockReason.LowDiskSpace,
                resolution = OptionResolution.OpenMemoryManagement,
            )
        }
        val advisories = buildList {
            if (capabilities.isMeteredNetwork) add(OptionAdvisory(OptionBlockReason.MeteredNetwork))
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateCatalogAgeRating(input: OptionCompatibilityInput): OptionAvailability {
        val policy: CatalogContentPolicy = input.catalogContentPolicy ?: return OptionAvailability.Available()
        if (policy.supportsAgeRating) {
            return OptionAvailability.Available()
        }
        val resolution = if (input.activeCatalogIsScraping && input.activeCatalogProviderId != null) {
            OptionResolution.SwitchProviderApiMode(input.activeCatalogProviderId)
        } else {
            null
        }
        return OptionAvailability.Blocked(
            reason = OptionBlockReason.ProviderPolicyUnsupported(policy.unsupportedReason),
            resolution = resolution,
        )
    }

    private fun evaluateCatalogAdultToggle(input: OptionCompatibilityInput): OptionAvailability {
        val policy: CatalogContentPolicy = input.catalogContentPolicy ?: return OptionAvailability.Available()
        if (policy.supportsAdultToggle) {
            return OptionAvailability.Available()
        }
        val resolution = if (input.activeCatalogIsScraping && input.activeCatalogProviderId != null) {
            OptionResolution.SwitchProviderApiMode(input.activeCatalogProviderId)
        } else {
            null
        }
        return OptionAvailability.Blocked(
            reason = OptionBlockReason.ProviderPolicyUnsupported(policy.unsupportedReason),
            resolution = resolution,
        )
    }

    private fun evaluateAmbientAnamorphic(
        capabilities: DeviceCapabilities,
        input: OptionCompatibilityInput,
    ): OptionAvailability {
        val advisories = buildList {
            if (capabilities.isNarrowPortraitOrPip && input.ambientAnamorphicEnabled) {
                add(OptionAdvisory(OptionBlockReason.NarrowViewportOrPip))
            }
        }
        return OptionAvailability.Available(advisories = advisories)
    }

    private fun evaluateSubtitleScale(
        capabilities: DeviceCapabilities,
        input: OptionCompatibilityInput,
    ): OptionAvailability {
        val advisories = buildList {
            if (capabilities.isNarrowPortraitOrPip && input.subtitleScale > 1.8f) {
                add(
                    OptionAdvisory(
                        reason = OptionBlockReason.OversizedSubtitlesOnNarrowScreen,
                        resolution = OptionResolution.ReduceSubtitleScale,
                    ),
                )
            }
        }
        return OptionAvailability.Available(advisories = advisories)
    }
}
