package com.pilldev.zenith.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicMaterialThemeState
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.DeviceCapabilities
import com.pilldev.zenith.domain.model.OptionCompatibilityInput
import com.pilldev.zenith.domain.model.OptionCompatibilityValidator
import com.pilldev.zenith.domain.model.ProviderAvailability
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.LocalZenithWidthSizeClass
import com.pilldev.zenith.ui.layout.calculateWindowSize
import com.pilldev.zenith.ui.layout.calculateZenithWidthSizeClass
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.LocalHazePerformanceMode
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.LocalHazeBlurStyle
import dev.chrisbanes.haze.blur.material3.Material3

/**
 * Material 3 Expressive vs Standard motion spring schemes matching M3 Expressive tokens.
 * Note: `compose-material3:1.9.0` keeps `MaterialExpressiveTheme` and `MotionScheme` `internal`,
 * so [ZenithTheme] exposes this scheme alongside `MaterialTheme` while respecting reduced-motion /
 * low-performance fallbacks.
 */
@Immutable
public class ZenithMotionScheme(
    private val defaultSpatialDamping: Float,
    private val defaultSpatialStiffness: Float,
    private val fastSpatialDamping: Float,
    private val fastSpatialStiffness: Float,
    private val slowSpatialDamping: Float,
    private val slowSpatialStiffness: Float,
    private val defaultEffectsDamping: Float,
    private val defaultEffectsStiffness: Float,
    private val fastEffectsDamping: Float,
    private val fastEffectsStiffness: Float,
    private val slowEffectsDamping: Float,
    private val slowEffectsStiffness: Float,
    public val isReducedMotion: Boolean = false,
) {
    public fun <T> defaultSpatial(): FiniteAnimationSpec<T> = if (isReducedMotion) snap() else spring(dampingRatio = defaultSpatialDamping, stiffness = defaultSpatialStiffness)

    public fun <T> fastSpatial(): FiniteAnimationSpec<T> = if (isReducedMotion) snap() else spring(dampingRatio = fastSpatialDamping, stiffness = fastSpatialStiffness)

    public fun <T> slowSpatial(): FiniteAnimationSpec<T> = if (isReducedMotion) snap() else spring(dampingRatio = slowSpatialDamping, stiffness = slowSpatialStiffness)

    /**
     * Near-critically damped spring for full-viewport navigation slides so pages glide smoothly
     * without bouncing past the viewport edge and exposing background gaps.
     */
    public fun <T> screenTransitionSpatial(): FiniteAnimationSpec<T> =
        if (isReducedMotion) snap() else spring(dampingRatio = 0.95f, stiffness = 320f)

    public fun <T> defaultEffects(): SpringSpec<T> = spring(dampingRatio = defaultEffectsDamping, stiffness = defaultEffectsStiffness)

    public fun <T> fastEffects(): SpringSpec<T> = spring(dampingRatio = fastEffectsDamping, stiffness = fastEffectsStiffness)

    public fun <T> slowEffects(): SpringSpec<T> = spring(dampingRatio = slowEffectsDamping, stiffness = slowEffectsStiffness)

    public companion object {
        public val Expressive: ZenithMotionScheme =
            ZenithMotionScheme(
                defaultSpatialDamping = 0.8f,
                defaultSpatialStiffness = 380f,
                fastSpatialDamping = 0.6f,
                fastSpatialStiffness = 800f,
                slowSpatialDamping = 0.8f,
                slowSpatialStiffness = 200f,
                defaultEffectsDamping = 1.0f,
                defaultEffectsStiffness = 1600f,
                fastEffectsDamping = 1.0f,
                fastEffectsStiffness = 3800f,
                slowEffectsDamping = 1.0f,
                slowEffectsStiffness = 800f,
                isReducedMotion = false,
            )

        public val Standard: ZenithMotionScheme =
            ZenithMotionScheme(
                defaultSpatialDamping = 0.9f,
                defaultSpatialStiffness = 700f,
                fastSpatialDamping = 0.9f,
                fastSpatialStiffness = 1400f,
                slowSpatialDamping = 0.9f,
                slowSpatialStiffness = 300f,
                defaultEffectsDamping = 1.0f,
                defaultEffectsStiffness = 1600f,
                fastEffectsDamping = 1.0f,
                fastEffectsStiffness = 3800f,
                slowEffectsDamping = 1.0f,
                slowEffectsStiffness = 800f,
                isReducedMotion = true,
            )
    }
}

public val LocalZenithMotionScheme: ProvidableCompositionLocal<ZenithMotionScheme> =
    staticCompositionLocalOf { ZenithMotionScheme.Expressive }

public val MaterialTheme.zenithMotion: ZenithMotionScheme
    @Composable
    @ReadOnlyComposable
    get() = LocalZenithMotionScheme.current

public val LocalImmersivePrimary: ProvidableCompositionLocal<Color?> = compositionLocalOf { null }
public val LocalIsDarkTheme: ProvidableCompositionLocal<Boolean> = compositionLocalOf { true }
public val LocalIsAmoledMode: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }
public val LocalBlurEnabled: ProvidableCompositionLocal<Boolean> = compositionLocalOf { true }
public val LocalDynamicIconColorEnabled: ProvidableCompositionLocal<Boolean> = compositionLocalOf { true }
public val LocalIsLowPerf: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }
public val LocalIsImmersiveEnabled: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }
public val LocalHazeState: ProvidableCompositionLocal<HazeState?> = compositionLocalOf { null }

public data class BlurSettings(
    val panels: Boolean = true,
    val cards: Boolean = true,
    val details: Boolean = true,
)

public val LocalBlurSettings: ProvidableCompositionLocal<BlurSettings> =
    compositionLocalOf {
        BlurSettings()
    }

@Composable
public fun rememberExpressivePreviewSwatches(isDark: Boolean): List<Color> {
    val seed = rememberPlatformWallpaperSeed(isDark)
    val state =
        rememberDynamicMaterialThemeState(
            seedColor = seed,
            isDark = isDark,
            style = PaletteStyle.TonalSpot,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            isAmoled = false,
        )
    val scheme = state.colorScheme
    return listOf(scheme.primary, scheme.secondary, scheme.tertiary)
}

@Composable
public fun ZenithTheme(
    darkModeConfig: DarkModeConfig = DarkModeConfig.SYSTEM,
    themeMode: ThemeMode = ThemeMode.ZENITH,
    amoledMode: Boolean = false,
    isImmersiveEnabled: Boolean = false,
    isBlurEnabled: Boolean = true,
    isBlurPanelsEnabled: Boolean = true,
    isBlurCardsEnabled: Boolean = true,
    isBlurDetailsEnabled: Boolean = true,
    isDynamicIconColorEnabled: Boolean = true,
    isLowPerf: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (darkModeConfig) {
            DarkModeConfig.DARK -> true
            DarkModeConfig.LIGHT -> false
            DarkModeConfig.SYSTEM -> isSystemInDarkTheme()
        }
    val deviceCapabilities: DeviceCapabilities = LocalDeviceCapabilities.current
    val effectiveSettings = remember(
        deviceCapabilities,
        darkModeConfig,
        themeMode,
        amoledMode,
        isImmersiveEnabled,
        isBlurEnabled,
        darkTheme,
    ) {
        OptionCompatibilityValidator.computeEffectiveSettings(
            capabilities = deviceCapabilities,
            providers = ProviderAvailability.NONE,
            input = OptionCompatibilityInput(
                themeMode = themeMode,
                darkModeConfig = darkModeConfig,
                systemDarkTheme = darkTheme,
                isAmoledEnabled = amoledMode,
                isImmersiveEnabled = isImmersiveEnabled,
                isBlurEnabled = isBlurEnabled,
            ),
        )
    }
    val effectiveThemeMode = effectiveSettings.effectiveThemeMode
    val effectiveAmoledMode = effectiveSettings.effectiveAmoled
    val effectiveImmersiveEnabled = effectiveSettings.effectiveImmersive
    val effectiveBlurEnabled = effectiveSettings.effectiveBlur && !isLowPerf

    val immersivePrimary = LocalImmersivePrimary.current

    val systemWallpaperSeed = rememberPlatformWallpaperSeed(darkTheme)
    val isImmersiveActive = effectiveImmersiveEnabled && immersivePrimary != null
    val seed = if (isImmersiveActive) immersivePrimary else systemWallpaperSeed

    val dynamicThemeState =
        rememberDynamicMaterialThemeState(
            seedColor = seed,
            isDark = darkTheme,
            style = if (isImmersiveActive) PaletteStyle.Content else PaletteStyle.TonalSpot,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
            isAmoled = effectiveAmoledMode && darkTheme,
        )

    val targetScheme =
        if (isImmersiveActive) {
            dynamicThemeState.colorScheme
        } else {
            when (effectiveThemeMode) {
                ThemeMode.EXPRESSIVE -> dynamicThemeState.colorScheme
                ThemeMode.ZENITH -> {
                    if (darkTheme) {
                        if (effectiveAmoledMode) ZenithNeonColorScheme.toAmoled() else ZenithNeonColorScheme
                    } else {
                        ZenithLightColorScheme
                    }
                }
                ThemeMode.STANDARD -> {
                    if (darkTheme) {
                        if (effectiveAmoledMode) StandardDarkColorScheme.toAmoled() else StandardDarkColorScheme
                    } else {
                        LightColorScheme
                    }
                }
            }
        }

    val windowSizeClass = calculateWindowSize()
    val zenithWidthSizeClass = calculateZenithWidthSizeClass()
    val performanceMode = if (isLowPerf) HazePerformanceMode.Performance else HazePerformanceMode.Default
    val motionScheme = if (isLowPerf) ZenithMotionScheme.Standard else ZenithMotionScheme.Expressive

    CompositionLocalProvider(
        LocalWindowSizeClass provides windowSizeClass,
        LocalZenithWidthSizeClass provides zenithWidthSizeClass,
        LocalZenithShapes provides DefaultZenithShapes,
        LocalZenithMotionScheme provides motionScheme,
        LocalBlurEnabled provides effectiveBlurEnabled,
        LocalDynamicIconColorEnabled provides isDynamicIconColorEnabled,
        LocalIsDarkTheme provides darkTheme,
        LocalIsAmoledMode provides (effectiveAmoledMode && darkTheme),
        LocalHazePerformanceMode provides performanceMode,
        LocalIsLowPerf provides isLowPerf,
        LocalIsImmersiveEnabled provides effectiveImmersiveEnabled,
        LocalEmphasizedTypography provides EmphasizedTypography,
        LocalBlurSettings provides
            remember(effectiveBlurEnabled, isBlurPanelsEnabled, isBlurCardsEnabled, isBlurDetailsEnabled, isLowPerf) {
                if (isLowPerf) {
                    BlurSettings(
                        panels = false,
                        cards = false,
                        details = false,
                    )
                } else {
                    BlurSettings(
                        panels = isBlurEnabled && isBlurPanelsEnabled,
                        cards = isBlurEnabled && isBlurCardsEnabled,
                        details = isBlurEnabled && isBlurDetailsEnabled,
                    )
                }
            },
    ) {
        val animatedScheme =
            if (isLowPerf) {
                targetScheme
            } else {
                targetScheme.animate(animationSpec = motionScheme.defaultEffects())
            }
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = CustomTypography,
            shapes = ExpressiveShapes,
        ) {
            val hazeMaterial3Style =
                HazeBlurStyle.Material3(containerColor = animatedScheme.surface) {
                    blurRadius(32.dp)
                    noiseFactor(0.03f)
                }
            CompositionLocalProvider(
                LocalHazeBlurStyle provides hazeMaterial3Style,
                content = content,
            )
        }
    }
}

@Composable
public fun DynamicPosterTheme(
    seedColor: Color?,
    isDark: Boolean = LocalIsDarkTheme.current,
    isAmoled: Boolean = LocalIsAmoledMode.current,
    content: @Composable () -> Unit,
) {
    if (seedColor == null) {
        content()
    } else {
        val dynamicThemeState =
            rememberDynamicMaterialThemeState(
                seedColor = seedColor,
                isDark = isDark,
                style = PaletteStyle.Content,
                specVersion = ColorSpec.SpecVersion.SPEC_2025,
                isAmoled = isAmoled,
            )
        val isLowPerf = LocalIsLowPerf.current
        val motionScheme = MaterialTheme.zenithMotion
        val animatedScheme =
            if (isLowPerf) {
                dynamicThemeState.colorScheme
            } else {
                dynamicThemeState.colorScheme.animate(animationSpec = motionScheme.defaultEffects())
            }
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
        ) {
            val hazeMaterial3Style =
                HazeBlurStyle.Material3(containerColor = animatedScheme.surface) {
                    blurRadius(32.dp)
                    noiseFactor(0.03f)
                }
            CompositionLocalProvider(
                LocalIsDarkTheme provides isDark,
                LocalIsAmoledMode provides isAmoled,
                LocalHazeBlurStyle provides hazeMaterial3Style,
                content = content,
            )
        }
    }
}

@Composable
public fun ColorScheme.animate(
    animationSpec: AnimationSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1600f),
): ColorScheme {
    val targetScheme = this
    val previousScheme = remember { mutableStateOf(targetScheme) }
    val currentScheme = remember { mutableStateOf(targetScheme) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetScheme) {
        if (targetScheme != currentScheme.value) {
            previousScheme.value = currentScheme.value
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = animationSpec,
            )
        }
    }

    val animated =
        if (progress.value < 1f) {
            lerpColorScheme(
                start = previousScheme.value,
                stop = targetScheme,
                fraction = progress.value,
            )
        } else {
            targetScheme
        }
    currentScheme.value = animated
    return animated
}
