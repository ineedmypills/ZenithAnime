package com.pilldev.zenith.feature.onboarding.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import com.pilldev.zenith.feature.onboarding.component.OnboardingComponent
import com.pilldev.zenith.feature.onboarding.store.OnboardingStore
import com.pilldev.zenith.ui.components.ZenithScaffold
import com.pilldev.zenith.ui.components.zenithFocusRing
import com.pilldev.zenith.ui.components.zenithPointerHand
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.horizontalMargin
import com.pilldev.zenith.ui.preview.FormFactorPreviews
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.ZenithTheme
import com.pilldev.zenith.ui.theme.zenithMotion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.onboarding_back
import zenith.core.ui.generated.resources.onboarding_next

@Composable
public fun OnboardingContent(
    component: OnboardingComponent,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by component.models.subscribeAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        component.labels.collect { label ->
            when (label) {
                OnboardingStore.Label.NavigateToHome -> onNavigateToHome()
                is OnboardingStore.Label.ShowMessage -> snackbarHostState.showSnackbar(label.message)
            }
        }
    }

    val motionScheme = MaterialTheme.zenithMotion
    val isLowPerf = LocalIsLowPerf.current
    val reduceMotion = isLowPerf || motionScheme.isReducedMotion
    val effectsFadeSpec = if (reduceMotion) motionScheme.fastEffects<Float>() else motionScheme.defaultEffects<Float>()
    val spatialOffsetSpec = motionScheme.defaultSpatial<IntOffset>()
    val horizontalMargin = LocalZenithWidthSizeClass.current.horizontalMargin
    val backInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val buttonShape = CircleShape

    ZenithScaffold(
        modifier = modifier,
        topBar = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
            ) {
                LinearProgressIndicator(
                    progress = { state.step.toFloat() / state.totalSteps },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                SnackbarHost(hostState = snackbarHostState)
                if (state.step in 2 until state.totalSteps) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalMargin, vertical = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { component.onIntent(OnboardingStore.Intent.PreviousStep) },
                                interactionSource = backInteraction,
                                shape = buttonShape,
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = buttonShape,
                                            interactionSource = backInteraction,
                                            focusable = false,
                                        ),
                            ) {
                                Text(stringResource(Res.string.onboarding_back))
                            }

                            Button(
                                onClick = { component.onIntent(OnboardingStore.Intent.NextStep) },
                                interactionSource = nextInteraction,
                                shape = buttonShape,
                                modifier =
                                    Modifier
                                        .weight(2f)
                                        .heightIn(min = 48.dp)
                                        .zenithPointerHand()
                                        .zenithFocusRing(
                                            shape = buttonShape,
                                            interactionSource = nextInteraction,
                                            focusable = false,
                                        ),
                            ) {
                                Text(stringResource(Res.string.onboarding_next))
                            }
                        }
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(effectsFadeSpec) togetherWith fadeOut(effectsFadeSpec)
                } else if (targetState > initialState) {
                    (
                        fadeIn(effectsFadeSpec) +
                            slideInHorizontally(spatialOffsetSpec) { it / 4 }
                    ).togetherWith(
                        fadeOut(effectsFadeSpec) +
                            slideOutHorizontally(spatialOffsetSpec) { -it / 4 },
                    )
                } else {
                    (
                        fadeIn(effectsFadeSpec) +
                            slideInHorizontally(spatialOffsetSpec) { -it / 4 }
                    ).togetherWith(
                        fadeOut(effectsFadeSpec) +
                            slideOutHorizontally(spatialOffsetSpec) { it / 4 },
                    )
                }
            },
            label = "OnboardingStep",
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) { currentStep ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = horizontalMargin, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (currentStep) {
                        1 -> {
                            val uriHandler = LocalUriHandler.current
                            WelcomeStep(
                                isAccepted = state.isLegalAccepted,
                                onAcceptedChange = { component.onIntent(OnboardingStore.Intent.SetLegalAccepted(it)) },
                                onGoogleSignIn = {
                                    val authUrl = component.getGoogleAuthUrl()
                                    if (!authUrl.isNullOrBlank()) {
                                        uriHandler.openUri(authUrl)
                                    }
                                },
                                onContinueLocally = { component.onIntent(OnboardingStore.Intent.NextStep) },
                            )
                        }
                        2 ->
                            AppearanceStep(
                                currentMode = state.themeMode,
                                isAmoled = state.isAmoledMode,
                                currentDarkConfig = state.darkModeConfig,
                                isImmersiveMode = state.isImmersiveMode,
                                onThemeModeChange = { component.onIntent(OnboardingStore.Intent.SetThemeMode(it)) },
                                onDarkModeConfigChange = {
                                    component.onIntent(OnboardingStore.Intent.SetDarkModeConfig(it))
                                },
                                onAmoledModeChange = { component.onIntent(OnboardingStore.Intent.SetAmoledMode(it)) },
                                onImmersiveModeChange = {
                                    component.onIntent(OnboardingStore.Intent.SetImmersiveMode(it))
                                },
                            )
                        3 ->
                            PlayerStep(
                                decoderType = state.decoderType,
                                anime4kType = state.anime4kType,
                                debandingEnabled = state.debandingEnabled,
                                casSharpenEnabled = state.casSharpenEnabled,
                                volumeNormalization = state.volumeNormalization,
                                isAutoSkipOpening = state.isAutoSkipOpening,
                                skipStep = state.skipStep,
                                seekStep = state.seekStep,
                                onDecoderTypeChange = { component.onIntent(OnboardingStore.Intent.SetDecoderType(it)) },
                                onAnime4kTypeChange = { component.onIntent(OnboardingStore.Intent.SetAnime4kType(it)) },
                                onDebandingEnabledChange = {
                                    component.onIntent(OnboardingStore.Intent.SetDebandingEnabled(it))
                                },
                                onCasSharpenEnabledChange = {
                                    component.onIntent(OnboardingStore.Intent.SetCasSharpenEnabled(it))
                                },
                                onVolumeNormalizationChange = {
                                    component.onIntent(OnboardingStore.Intent.SetVolumeNormalization(it))
                                },
                                onAutoSkipOpeningChange = {
                                    component.onIntent(OnboardingStore.Intent.SetAutoSkipOpening(it))
                                },
                                onSkipStepChange = { component.onIntent(OnboardingStore.Intent.SetSkipStep(it)) },
                                onSeekStepChange = { component.onIntent(OnboardingStore.Intent.SetSeekStep(it)) },
                            )
                        4 ->
                            ProviderStep(
                                repoUrl = state.repoUrl,
                                onRepoUrlChange = { component.onIntent(OnboardingStore.Intent.SetRepoUrl(it)) },
                                onFinish = { component.onIntent(OnboardingStore.Intent.FinishOnboarding) },
                                onSkip = {
                                    component.onIntent(OnboardingStore.Intent.SetRepoUrl(""))
                                    component.onIntent(OnboardingStore.Intent.FinishOnboarding)
                                },
                                onBack = { component.onIntent(OnboardingStore.Intent.PreviousStep) },
                            )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        if (state.isLoading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                        .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 320.dp).padding(horizontal = horizontalMargin),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    if (state.loadingText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = state.loadingText, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun OnboardingContentPreview() {
    val previewComponent =
        remember {
            object : OnboardingComponent {
                override val models: Value<OnboardingStore.State> = MutableValue(OnboardingStore.State())
                override val labels: Flow<OnboardingStore.Label> = emptyFlow()

                override fun onIntent(intent: OnboardingStore.Intent) {}

                override fun getGoogleAuthUrl(): String? = null
            }
        }
    ZenithTheme {
        OnboardingContent(
            component = previewComponent,
            onNavigateToHome = {},
        )
    }
}
