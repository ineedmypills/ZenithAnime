package com.pilldev.zenith.feature.player.component

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.router.slot.SlotNavigation
import com.arkivanov.decompose.router.slot.activate
import com.arkivanov.decompose.router.slot.childSlot
import com.arkivanov.decompose.router.slot.dismiss
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.arkivanov.mvikotlin.core.instancekeeper.getStore
import com.arkivanov.mvikotlin.extensions.coroutines.labels
import com.arkivanov.mvikotlin.extensions.coroutines.states
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.model.VideoOptionsPersistence
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.session.PlatformMediaSession
import com.pilldev.zenith.feature.player.session.PlayerMediaSessionController
import com.pilldev.zenith.feature.player.store.PlayerStore
import com.pilldev.zenith.feature.player.store.PlayerStoreFactory
import com.pilldev.zenith.ui.decompose.asValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

@Serializable
private data object SettingsConfig

@Serializable
private data object EpisodeConfig

public class DefaultPlayerComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        private val storeFactory: PlayerStoreFactory,
        override val playerSettingsManager: PlayerSettingsRepository,
        override val player: ZenithPlayer,
        private val appDispatchers: AppDispatchers,
        private val platformMediaSession: PlatformMediaSession,
    ) : PlayerComponent,
        ComponentContext by componentContext {
        private val store = instanceKeeper.getStore { storeFactory.create() }
        private val scope = CoroutineScope(appDispatchers.main + SupervisorJob())
        private val mediaSessionController =
            PlayerMediaSessionController(
                player = player,
                platformSession = platformMediaSession,
                scope = scope,
                onSelectEpisode = { episodeNumber ->
                    store.accept(PlayerStore.Intent.SelectEpisode(episodeNumber))
                },
            )

        override val models: Value<PlayerStore.State> = asValue(store, appDispatchers.main)

        override val labels: Flow<PlayerStore.Label> = store.labels

        private val settingsNav = SlotNavigation<SettingsConfig>()
        private val episodeNav = SlotNavigation<EpisodeConfig>()

        override val settingsDialogSlot: Value<ChildSlot<*, PlayerComponent.SettingsDialogChild>> =
            childSlot(
                source = settingsNav,
                serializer = SettingsConfig.serializer(),
                handleBackButton = true,
                key = "PlayerSettingsDialogSlot",
            ) { _, _ -> PlayerComponent.SettingsDialogChild.Settings }

        override val episodeDialogSlot: Value<ChildSlot<*, PlayerComponent.EpisodeDialogChild>> =
            childSlot(
                source = episodeNav,
                serializer = EpisodeConfig.serializer(),
                handleBackButton = true,
                key = "PlayerEpisodeDialogSlot",
            ) { _, _ -> PlayerComponent.EpisodeDialogChild.Episode }

        override fun onOpenSettingsDialog() {
            settingsNav.activate(SettingsConfig)
        }

        override fun onDismissSettingsDialog() {
            settingsNav.dismiss()
        }

        override fun onOpenEpisodeDialog() {
            episodeNav.activate(EpisodeConfig)
        }

        override fun onDismissEpisodeDialog() {
            episodeNav.dismiss()
        }

        init {
            scope.launch {
                store.labels.collect { label ->
                    if (label is PlayerStore.Label.AddExternalSubtitle) {
                        player.addExternalSubtitleTrack(label.url, label.title)
                    }
                }
            }

            scope.launch { playerSettingsManager.decoderType.collect { player.updateDecoder(it) } }
            scope.launch {
                combine(
                    playerSettingsManager.useGpuNext,
                    playerSettingsManager.useVulkan,
                ) { gpuNext, vulkan ->
                    player.updateRenderBackend(useGpuNext = gpuNext, useVulkan = vulkan)
                }.collect()
            }
            scope.launch {
                combine(
                    playerSettingsManager.debandingEnabled,
                    playerSettingsManager.defaultShaders,
                ) { enabled, shaders ->
                    enabled to VideoOptionsPersistence.readDebandPreset(shaders)
                }.collect { (enabled, preset) ->
                    player.updateDebanding(enabled, preset)
                }
            }
            scope.launch {
                playerSettingsManager.defaultShaders.collect { shaders ->
                    player.updateToneMapping(VideoOptionsPersistence.readToneMappingAlgorithm(shaders))
                }
            }
            scope.launch { playerSettingsManager.volumeNormalization.collect { player.updateVolumeNormalization(it) } }
            scope.launch {
                combine(
                    playerSettingsManager.anime4kDarken,
                    playerSettingsManager.anime4kThin,
                    playerSettingsManager.anime4kDeblur,
                ) { darken, thin, deblur -> Triple(darken, thin, deblur) }
                    .combine(
                        combine(
                            playerSettingsManager.krigBilateralEnabled,
                            playerSettingsManager.casSharpenEnabled,
                        ) { krig, cas -> krig to cas },
                    ) { (darken, thin, deblur), _ ->
                        player.updateAnime4kPostFilters(darken = darken, thin = thin, deblur = deblur)
                    }.collect()
            }
            scope.launch { playerSettingsManager.mpvHighQualityScaling.collect { player.updateMpvHighQualityScaling(it) } }
            scope.launch {
                combine(
                    playerSettingsManager.activeInterpolationEngine,
                    playerSettingsManager.mpvTemporalConfig,
                    playerSettingsManager.mvToolsConfig,
                    playerSettingsManager.rifeConfig,
                ) { engine, temporal, mv, rife ->
                    player.updateInterpolation(
                        engine = engine,
                        mpvConfig = temporal,
                        mvToolsConfig = mv,
                        rifeConfig = rife,
                    )
                }.collect()
            }
            scope.launch { playerSettingsManager.mpvAntiRinging.collect { player.updateMpvAntiRinging(it) } }
            scope.launch {
                combine(
                    playerSettingsManager.brightnessVal,
                    playerSettingsManager.saturationVal,
                    playerSettingsManager.contrastVal,
                ) { b, s, c -> Triple(b, s, c) }
                    .combine(
                        combine(
                            playerSettingsManager.gammaVal,
                            playerSettingsManager.hueVal,
                            playerSettingsManager.sharpnessVal,
                        ) { g, h, sh -> Triple(g, h, sh) },
                    ) { (b, s, c), (g, h, sh) ->
                        player.updateColorSettings(
                            brightness = b,
                            saturation = s,
                            contrast = c,
                            gamma = g,
                            hue = h,
                            sharpness = sh,
                        )
                    }.collect()
            }
            scope.launch {
                combine(
                    playerSettingsManager.anime4kType,
                    playerSettingsManager.anime4kMode,
                ) { type, mode ->
                    player.updateAnime4kPreset(type = type, mode = mode)
                }.collect()
            }
            scope.launch {
                combine(
                    playerSettingsManager.anime4kStrength,
                    playerSettingsManager.hdrExposure,
                    playerSettingsManager.hdrContrast,
                ) { str, exp, cnt ->
                    player.updateShaderOptions(
                        anime4kStrength = str,
                        hdrExposure = exp,
                        hdrContrast = cnt,
                    )
                }.collect()
            }
            scope.launch { playerSettingsManager.subtitleFontScale.collect { player.setSubtitleScale(it) } }
            scope.launch { playerSettingsManager.subtitleDelay.collect { player.setSubtitleDelay(it) } }
            scope.launch { playerSettingsManager.preferredSubtitleLanguage.collect { player.setPreferredSubtitleLanguage(it) } }
            scope.launch {
                player.playbackError.collect { errorMsg ->
                    if (!errorMsg.isNullOrBlank()) {
                        store.accept(PlayerStore.Intent.OnError(errorMsg))
                        player.clearPlaybackError()
                    }
                }
            }
            mediaSessionController.start()
            scope.launch {
                store.states.collect { st ->
                    val title = st.russianName?.takeIf { it.isNotBlank() } ?: st.animeName
                    val subtitle = st.selectedTranslation?.name.orEmpty()
                    val canGoPrevious = st.currentEpisodeNumber > 1
                    val canGoNext = st.episodes.any { it.number == st.currentEpisodeNumber + 1 }
                    mediaSessionController.updateEpisodeContext(
                        animeId = st.animeId,
                        title = title,
                        subtitle = subtitle,
                        episodeNumber = st.currentEpisodeNumber,
                        canGoPrevious = canGoPrevious,
                        canGoNext = canGoNext,
                    )
                }
            }

            lifecycle.doOnDestroy {
                mediaSessionController.close()
                scope.cancel()
                player.stop()
            }
        }

        public override fun onIntent(intent: PlayerStore.Intent) {
            store.accept(intent)
        }
    }
