package com.pilldev.zenith.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import co.touchlab.kermit.Logger
import coil3.SingletonImageLoader
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.pilldev.zenith.desktop.control.ZenithControlServer
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.desktop.di.create
import com.pilldev.zenith.domain.diagnostics.SessionLogBuffer
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.navigation.DeepLinkTarget
import com.pilldev.zenith.navigation.DefaultDeepLinkRouter
import com.pilldev.zenith.navigation.MainComponent
import com.pilldev.zenith.navigation.RootComponent
import com.pilldev.zenith.navigation.RootContent
import com.pilldev.zenith.ui.components.AppIconVariant
import com.pilldev.zenith.ui.components.ZenithIconPainter
import com.pilldev.zenith.ui.theme.LocalHazeState
import com.pilldev.zenith.ui.theme.ZenithTheme
import dev.chrisbanes.haze.rememberHazeState
import dev.nucleusframework.core.runtime.DeepLinkHandler
import dev.nucleusframework.core.runtime.SingleInstanceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

public fun parseControlPort(args: Array<String>): Int? {
    val index = args.indexOf("--control")
    if (index >= 0 && index + 1 < args.size) {
        return args[index + 1].toIntOrNull()
    }
    for (arg in args) {
        if (arg.startsWith("--control=")) {
            return arg.removePrefix("--control=").toIntOrNull()
        }
    }
    return null
}

internal fun configureDesktopSystemProperties(args: Array<String> = emptyArray()) {
    System.setProperty("compose.interop.blending", "true")
    if (System.getProperty("slf4j.provider").isNullOrBlank()) {
        System.setProperty("slf4j.provider", "org.slf4j.helpers.NOP_FallbackServiceProvider")
    }
    if (System.getProperty("slf4j.internal.verbosity").isNullOrBlank()) {
        System.setProperty("slf4j.internal.verbosity", "ERROR")
    }
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    if (osName.contains("win") && System.getProperty("skiko.renderApi").isNullOrBlank()) {
        System.setProperty("skiko.renderApi", "OPENGL")
    }
    if ("--low-perf" in args && System.getProperty("zenith.lowPerf").isNullOrBlank()) {
        System.setProperty("zenith.lowPerf", "true")
    }
    // Preload Skiko before BundledSQLiteDriver/QuickJS so system libstdc++ RTTI symbols bind first on Linux.
    runCatching {
        org.jetbrains.skiko.Library
            .load()
    }.onFailure { error ->
        Logger.withTag("ZenithDesktop").w(error) { "Early Skiko native library preload skipped" }
    }
}

public fun main(args: Array<String>) {
    configureDesktopSystemProperties(args)
    SessionLogBuffer.installShared()
    Logger.setTag("ZenithDesktop")
    Logger.i { "Starting Zenith.App Desktop Application" }

    val lifecycle = LifecycleRegistry()
    val rootContext = DefaultComponentContext(lifecycle = lifecycle)
    val component = DesktopApplicationComponent::class.create()

    SingletonImageLoader.setSafe {
        component.imageLoader
    }

    loadInstalledProvidersAsync(component)

    val controlPort = parseControlPort(args)
    if (controlPort == null) {
        DeepLinkHandler.captureFromArgs(args)
        DeepLinkHandler.installAwtAppleEventHandler()
    }
    val controlServer = startControlServer(controlPort, component)
    launchDesktopApplication(component, rootContext, controlServer, args, enforceSingleInstance = controlPort == null)
}

private fun startControlServer(
    controlPort: Int?,
    component: DesktopApplicationComponent,
): ZenithControlServer? =
    controlPort?.let { port ->
        ZenithControlServer(
            requestedPort = port,
            component = component,
            dispatchers = component.appDispatchers,
        ).apply { start() }
    }

private fun launchDesktopApplication(
    component: DesktopApplicationComponent,
    rootContext: DefaultComponentContext,
    controlServer: ZenithControlServer?,
    args: Array<String>,
    enforceSingleInstance: Boolean,
) {
    application {
        var restoreRequestCount by remember { mutableIntStateOf(0) }
        if (enforceSingleInstance) {
            val isPrimary =
                remember {
                    SingleInstanceManager.isSingleInstance(
                        onRestoreFileCreated = { DeepLinkHandler.writeUriTo(this) },
                        onRestoreRequest = {
                            DeepLinkHandler.readUriFrom(this)
                            restoreRequestCount++
                        },
                    )
                }
            if (!isPrimary) {
                exitApplication()
                return@application
            }
        }
        DesktopWindowScope(
            component = component,
            rootContext = rootContext,
            controlServer = controlServer,
            cliArgs = args,
            restoreRequestCount = restoreRequestCount,
            onExit = {
                controlServer?.stop()
                exitApplication()
            },
        )
    }
}

public fun main() {
    main(emptyArray())
}

private fun loadInstalledProvidersAsync(component: DesktopApplicationComponent) {
    CoroutineScope(SupervisorJob() + component.appDispatchers.io).launch {
        runCatching {
            Logger.d { "ZenithDesktop: Loading installed dynamic providers" }
            component.providerLoader.loadInstalled()
        }.onFailure { error ->
            Logger.e(error) { "ZenithDesktop: Failed to load installed providers" }
        }
    }
}

private fun routeDesktopDeepLink(
    uriString: String,
    router: DefaultDeepLinkRouter,
    rootComponent: RootComponent,
    component: DesktopApplicationComponent,
    scope: CoroutineScope,
) {
    router.route(
        uriString = uriString,
        rootComponent = rootComponent,
        onAddRepository = { repoUrl ->
            scope.launch(component.appDispatchers.io) {
                component.extensionRepoRepository.addRepository(repoUrl)
            }
        },
    )
}

@Composable
private fun DesktopWindowScope(
    component: DesktopApplicationComponent,
    rootContext: DefaultComponentContext,
    controlServer: ZenithControlServer? = null,
    cliArgs: Array<String> = emptyArray(),
    restoreRequestCount: Int = 0,
    onExit: () -> Unit,
) {
    val rootComponent =
        remember(component, rootContext) {
            component.rootComponentFactory(rootContext) {}
        }
    val deepLinkRouter = remember { DefaultDeepLinkRouter() }
    val deepLinkScope = rememberCoroutineScope()
    LaunchedEffect(rootComponent, cliArgs) {
        DeepLinkHandler.setHandler(cliArgs) { uri ->
            routeDesktopDeepLink(
                uriString = uri.toString(),
                router = deepLinkRouter,
                rootComponent = rootComponent,
                component = component,
                scope = deepLinkScope,
            )
        }
        if (DeepLinkHandler.uri == null) {
            val target = deepLinkRouter.parseCliArgs(cliArgs)
            if (target != null && target !is DeepLinkTarget.Unknown) {
                deepLinkRouter.route(
                    target = target,
                    rootComponent = rootComponent,
                    onAddRepository = { repoUrl ->
                        launch(component.appDispatchers.io) {
                            component.extensionRepoRepository.addRepository(repoUrl)
                        }
                    },
                )
            }
        }
    }
    val currentAppIcon by component.themeManager.appIcon
        .collectAsState()
    val appIconVariant = remember(currentAppIcon) { AppIconVariant.fromId(currentAppIcon) }
    val appIcon = remember(appIconVariant) { ZenithIconPainter(variant = appIconVariant) }
    val mainHazeState = rememberHazeState()
    val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)

    val toggleFullscreen =
        remember(windowState) {
            {
                windowState.placement =
                    if (windowState.placement == WindowPlacement.Fullscreen) {
                        WindowPlacement.Floating
                    } else {
                        WindowPlacement.Fullscreen
                    }
            }
        }

    val toggleTheme =
        remember(component) {
            {
                val themeManager = component.themeManager
                val nextDark =
                    if (themeManager.darkModeConfig.value == DarkModeConfig.DARK) {
                        DarkModeConfig.LIGHT
                    } else {
                        DarkModeConfig.DARK
                    }
                themeManager.setDarkModeConfig(nextDark)
            }
        }

    Window(
        onCloseRequest = onExit,
        title = "Zenith.App",
        icon = appIcon,
        state = windowState,
        onKeyEvent = { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown) {
                val isCtrl = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
                val isShift = keyEvent.isShiftPressed
                when {
                    keyEvent.key == Key.Escape -> {
                        if (rootComponent.overlaySlot.value.child != null) {
                            rootComponent.dismissOverlay()
                            true
                        } else if (rootComponent.childStack.value.active.instance is RootComponent.Child.Player) {
                            false
                        } else {
                            rootComponent.onBack()
                        }
                    }
                    isCtrl && !isShift && (keyEvent.key == Key.K || keyEvent.key == Key.P) -> {
                        rootComponent.openCommandPalette()
                        true
                    }
                    isCtrl && isShift && keyEvent.key == Key.P -> {
                        rootComponent.navigateToProviderSettings("community")
                        true
                    }
                    isCtrl && isShift && keyEvent.key == Key.I -> {
                        rootComponent.navigateToBookmarkImport()
                        true
                    }
                    (isCtrl && keyEvent.key == Key.Slash) || keyEvent.key == Key.F1 -> {
                        rootComponent.openShortcutsDialog()
                        true
                    }
                    keyEvent.key == Key.F11 -> {
                        toggleFullscreen()
                        true
                    }
                    isCtrl && !isShift && keyEvent.key == Key.One -> {
                        rootComponent.navigateToMain(MainComponent.Tab.HOME)
                        true
                    }
                    isCtrl && !isShift && (keyEvent.key == Key.Two || keyEvent.key == Key.F) -> {
                        rootComponent.navigateToMain(MainComponent.Tab.SEARCH)
                        true
                    }
                    isCtrl && !isShift && keyEvent.key == Key.Three -> {
                        rootComponent.navigateToMain(MainComponent.Tab.BOOKMARKS)
                        true
                    }
                    isCtrl && !isShift && (keyEvent.key == Key.Four || keyEvent.key == Key.Comma) -> {
                        rootComponent.navigateToMain(MainComponent.Tab.SETTINGS)
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        },
    ) {
        val composeWindow = this.window
        LaunchedEffect(composeWindow) {
            composeWindow.minimumSize = java.awt.Dimension(360, 480)
        }
        LaunchedEffect(composeWindow, restoreRequestCount) {
            if (restoreRequestCount > 0) {
                composeWindow.toFront()
                composeWindow.requestFocus()
            }
        }
        DisposableEffect(rootComponent, composeWindow) {
            controlServer?.attach(rootComponent, composeWindow)
            onDispose {
                controlServer?.detach()
            }
        }
        val themeManager = component.themeManager
        val currentThemeMode by themeManager.themeMode.collectAsState()
        val isAmoled by themeManager.isAmoledMode.collectAsState()
        val darkModeConfig by themeManager.darkModeConfig.collectAsState()
        val isImmersiveEnabled by themeManager.isImmersiveModeEnabled.collectAsState()
        val isBlurEnabled by themeManager.isBlurEnabled.collectAsState()
        val isBlurPanelsEnabled by themeManager.isBlurPanelsEnabled.collectAsState()
        val isBlurCardsEnabled by themeManager.isBlurCardsEnabled.collectAsState()
        val isBlurDetailsEnabled by themeManager.isBlurDetailsEnabled.collectAsState()
        val isDynamicIconColorEnabled by themeManager.isDynamicIconColorEnabled.collectAsState()
        val isLowPerf by component.systemStatusManager.isPowerSaveMode.collectAsState()
        val isOfflineModeUserEnabled by component.playerSettingsManager.isOfflineMode.collectAsState()
        val vsStatus by component.playerSettingsManager.vapourSynthStatus.collectAsState()
        val hasMpv = remember {
            com.pilldev.zenith.feature.player.player.mpv.MpvDetector
                .getGuide()
                .isInstalled
        }
        val desktopCapabilities = com.pilldev.zenith.ui.compatibility.rememberPlatformDeviceCapabilities(
            isPowerSaveMode = isLowPerf,
            isOffline = isOfflineModeUserEnabled,
            isOfflineModeUserEnabled = isOfflineModeUserEnabled,
            hasMpvEngine = hasMpv,
            hasVapourSynth = vsStatus.isVapourSynthInstalled,
            vapourSynthMissingDetail = vsStatus.diagnosticMessage,
        )

        CompositionLocalProvider(
            com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities provides desktopCapabilities,
        ) {
            ZenithTheme(
                darkModeConfig = darkModeConfig,
                themeMode = currentThemeMode,
                amoledMode = isAmoled,
                isImmersiveEnabled = isImmersiveEnabled && !isLowPerf,
                isBlurEnabled = isBlurEnabled && !isLowPerf,
                isBlurPanelsEnabled = isBlurPanelsEnabled,
                isBlurCardsEnabled = isBlurCardsEnabled,
                isBlurDetailsEnabled = isBlurDetailsEnabled,
                isDynamicIconColorEnabled = isDynamicIconColorEnabled,
                isLowPerf = isLowPerf,
            ) {
                val fullscreenController = remember(windowState.placement) {
                    com.pilldev.zenith.ui.WindowFullscreenController(
                        isFullscreen = windowState.placement == WindowPlacement.Fullscreen,
                        toggleFullscreen = toggleFullscreen,
                    )
                }
                CompositionLocalProvider(
                    LocalHazeState provides mainHazeState,
                    com.pilldev.zenith.ui.LocalWindowFullscreenController provides fullscreenController,
                    com.pilldev.zenith.ui.haptic.LocalHapticManager provides component.hapticFeedbackManager,
                    com.pilldev.zenith.ui.permission.LocalNotificationPermissionManager provides component.notificationPermissionManager,
                    com.pilldev.zenith.ui.updater.LocalAppUpdater provides component.appUpdater,
                ) {
                    RootContent(
                        component = rootComponent,
                        onToggleFullscreen = toggleFullscreen,
                        onToggleTheme = toggleTheme,
                    )
                }
            }
        }
    }
}
