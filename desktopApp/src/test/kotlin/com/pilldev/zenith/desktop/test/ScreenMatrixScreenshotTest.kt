package com.pilldev.zenith.desktop.test

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.desktop.di.create
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.navigation.MainComponent
import com.pilldev.zenith.navigation.RootComponent
import com.pilldev.zenith.ui.layout.LocalNavigationSuiteType
import com.pilldev.zenith.ui.layout.LocalWindowSizeClass
import com.pilldev.zenith.ui.layout.NavigationSuiteType
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.ZenithTheme
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

public class ScreenMatrixScreenshotTest {
    private data class DeviceSpec(
        val id: String,
        val widthDp: Int,
        val heightDp: Int,
        val density: Float,
    )

    private data class ThemeSpec(
        val id: String,
        val themeMode: ThemeMode,
        val darkModeConfig: DarkModeConfig,
        val amoledMode: Boolean = false,
    )

    private val devices =
        listOf(
            DeviceSpec(id = "phone", widthDp = 412, heightDp = 915, density = 2f),
            DeviceSpec(id = "foldable", widthDp = 673, heightDp = 841, density = 2f),
            DeviceSpec(id = "tablet", widthDp = 1024, heightDp = 768, density = 1.5f),
            DeviceSpec(id = "desktop", widthDp = 1280, heightDp = 800, density = 1f),
        )

    private val themes =
        listOf(
            ThemeSpec(id = "zenith-dark", themeMode = ThemeMode.ZENITH, darkModeConfig = DarkModeConfig.DARK),
            ThemeSpec(
                id = "zenith-amoled",
                themeMode = ThemeMode.ZENITH,
                darkModeConfig = DarkModeConfig.DARK,
                amoledMode = true,
            ),
            ThemeSpec(id = "zenith-light", themeMode = ThemeMode.ZENITH, darkModeConfig = DarkModeConfig.LIGHT),
            ThemeSpec(id = "expressive-dark", themeMode = ThemeMode.EXPRESSIVE, darkModeConfig = DarkModeConfig.DARK),
            ThemeSpec(
                id = "expressive-amoled",
                themeMode = ThemeMode.EXPRESSIVE,
                darkModeConfig = DarkModeConfig.DARK,
                amoledMode = true,
            ),
            ThemeSpec(id = "expressive-light", themeMode = ThemeMode.EXPRESSIVE, darkModeConfig = DarkModeConfig.LIGHT),
            ThemeSpec(id = "standard-dark", themeMode = ThemeMode.STANDARD, darkModeConfig = DarkModeConfig.DARK),
            ThemeSpec(id = "standard-light", themeMode = ThemeMode.STANDARD, darkModeConfig = DarkModeConfig.LIGHT),
        )

    @Test
    public fun captureScreenMatrix() {
        if (System.getenv("ZENITH_CAPTURE_SCREENSHOTS") != "true") {
            return
        }

        val outDirPath = System.getenv("ZENITH_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() } ?: "build/screenshots"
        val outDir = File(outDirPath).apply { mkdirs() }
        val posterLoader = ScreenshotPosterLoader.install(File(outDir, ".poster-cache").apply { mkdirs() })
        ScreenshotPosterLoader.preload(posterLoader, ScreenshotScreenFixtures.preloadUrls())

        val di = DesktopApplicationComponent::class.create()
        val lifecycle = LifecycleRegistry().apply { resume() }
        val root = di.rootComponentFactory(DefaultComponentContext(lifecycle)) {}
        val mainChild = root.childStack.value.active.instance as RootComponent.Child.Main
        mainChild.component.selectTab(MainComponent.Tab.SETTINGS)
        val settingsComponent = (mainChild.component.childStack.value.active.instance as MainComponent.Child.Settings).component

        val screenFilter = parseFilter(System.getenv("ZENITH_SCREENSHOT_SCREENS"))
        val themeFilter = parseFilter(System.getenv("ZENITH_SCREENSHOT_THEMES"))
        val deviceFilter = parseFilter(System.getenv("ZENITH_SCREENSHOT_DEVICES"))
        val localeFilter = parseFilter(System.getenv("ZENITH_SCREENSHOT_LOCALES"))
        val minify = System.getenv("ZENITH_SCREENSHOT_MINIFY") == "true"
        val activeThemes = themes.filter { themeFilter == null || it.id in themeFilter }
        val activeDevices = devices.filter { deviceFilter == null || it.id in deviceFilter }

        val originalLocale = Locale.getDefault()
        val localeTargets: List<String?> = localeFilter?.toList() ?: listOf(null)

        var generatedCount = 0
        try {
            for (localeCode in localeTargets) {
                val effectiveLocale = localeCode ?: "ru"
                if (localeCode != null) {
                    Locale.setDefault(
                        if (localeCode == "ru") {
                            Locale.forLanguageTag("ru-RU")
                        } else {
                            Locale.ENGLISH
                        },
                    )
                }
                val activeScreens =
                    ScreenshotScreenFixtures
                        .buildAll(settingsComponent, localeCode = effectiveLocale, minified = minify)
                        .filter { screenFilter == null || it.id in screenFilter }

                for (theme in activeThemes) {
                    for (device in activeDevices) {
                        for (screen in activeScreens) {
                            val relPath =
                                if (localeCode != null) {
                                    "$localeCode/${theme.id}/${device.id}/${screen.id}.png"
                                } else {
                                    "${theme.id}/${device.id}/${screen.id}.png"
                                }
                            val targetFile = File(outDir, relPath)
                            targetFile.parentFile?.mkdirs()
                            renderToPng(
                                device = device,
                                theme = theme,
                                outFile = targetFile,
                                content = screen.content,
                            )
                            generatedCount++
                        }
                    }
                }
            }
        } finally {
            Locale.setDefault(originalLocale)
        }
        assertTrue(generatedCount > 0, "Expected at least one screenshot to be generated")
        println("[ZenithScreenshots] Generated $generatedCount PNGs in ${outDir.absolutePath}")
    }

    private fun parseFilter(raw: String?): Set<String>? =
        raw
            ?.split(",")
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    private fun renderToPng(
        device: DeviceSpec,
        theme: ThemeSpec,
        outFile: File,
        content: @Composable () -> Unit,
    ) {
        val scene = createScene(device = device, theme = theme, content = content)
        try {
            scene.render(nanoTime = 0L)
            Thread.sleep(25)
            scene.render(nanoTime = 50_000_000L)
            Thread.sleep(25)
            scene.render(nanoTime = 200_000_000L)
            Thread.sleep(25)
            val image = scene.render(nanoTime = 400_000_000L)
            val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("Failed to encode PNG for ${outFile.name}")
            outFile.writeBytes(data.bytes)
        } finally {
            scene.close()
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    private fun createScene(
        device: DeviceSpec,
        theme: ThemeSpec,
        content: @Composable () -> Unit,
    ): ImageComposeScene =
        ImageComposeScene(
            width = (device.widthDp * device.density).roundToInt(),
            height = (device.heightDp * device.density).roundToInt(),
            density = Density(device.density),
        ) {
            val windowSizeClass =
                remember(device) {
                    WindowSizeClass.calculateFromSize(DpSize(device.widthDp.dp, device.heightDp.dp))
                }
            val navSuiteType =
                if (device.widthDp >= 600) NavigationSuiteType.NavigationRail else NavigationSuiteType.NavigationBar
            val hazeState = rememberHazeState()
            ZenithTheme(
                darkModeConfig = theme.darkModeConfig,
                themeMode = theme.themeMode,
                amoledMode = theme.amoledMode,
                isLowPerf = true,
            ) {
                CompositionLocalProvider(
                    LocalWindowSizeClass provides windowSizeClass,
                    LocalNavigationSuiteType provides navSuiteType,
                    LocalHazeState provides hazeState,
                ) {
                    content()
                }
            }
        }
}
