package com.pilldev.zenith

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.arkivanov.decompose.retainedComponent
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.navigation.RootContent
import com.pilldev.zenith.ui.theme.ZenithTheme

internal fun resolveIsDarkTheme(
    darkModeConfig: DarkModeConfig,
    isSystemDark: Boolean,
): Boolean =
    when (darkModeConfig) {
        DarkModeConfig.DARK -> true
        DarkModeConfig.LIGHT -> false
        DarkModeConfig.SYSTEM -> isSystemDark
    }

public class MainActivity : ComponentActivity() {
    private val appComponent by lazy {
        (application as ZenithApplication).appComponent
    }

    private val rootComponent by lazy {
        retainedComponent { componentContext ->
            appComponent.rootComponentFactory(componentContext, ::finish)
        }
    }

    private var latestIsDarkTheme: Boolean = true

    private val powerSaveReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                appComponent.systemStatusManager.updatePowerSaveMode()
            }
        }

    public override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        androidx.core.view.WindowCompat
            .setDecorFitsSystemWindows(window, false)

        registerReceiver(
            powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
        )

        setupSplashScreen(splashScreen)
        handleOAuthIntent(intent)
        handleNotificationIntent(intent)
        handleDeepLinkIntent(intent)

        setContent {
            MainScreenContent()
        }
    }

    public override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyZenithSystemBars(isDarkTheme = latestIsDarkTheme)
    }

    public override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyZenithSystemBars(isDarkTheme = latestIsDarkTheme)
        }
    }

    @Composable
    private fun MainScreenContent() {
        val themeManager = appComponent.themeManager
        val currentThemeMode by themeManager.themeMode.collectAsState()
        val isAmoled by themeManager.isAmoledMode.collectAsState()
        val darkModeConfig by themeManager.darkModeConfig.collectAsState()
        val isImmersiveEnabled by themeManager.isImmersiveModeEnabled.collectAsState()
        val isBlurEnabled by themeManager.isBlurEnabled.collectAsState()
        val isBlurPanelsEnabled by themeManager.isBlurPanelsEnabled.collectAsState()
        val isBlurCardsEnabled by themeManager.isBlurCardsEnabled.collectAsState()
        val isBlurDetailsEnabled by themeManager.isBlurDetailsEnabled.collectAsState()
        val isDynamicIconColorEnabled by themeManager.isDynamicIconColorEnabled.collectAsState()
        val isLowPerf by appComponent.systemStatusManager.isPowerSaveMode.collectAsState()
        val appIcon by themeManager.appIcon.collectAsState()

        val isDarkTheme = resolveIsDarkTheme(
            darkModeConfig = darkModeConfig,
            isSystemDark = isSystemInDarkTheme(),
        )
        val view = LocalView.current
        val configuration = LocalConfiguration.current
        latestIsDarkTheme = isDarkTheme

        DisposableEffect(isDarkTheme, configuration, view) {
            applyZenithSystemBars(isDarkTheme = isDarkTheme, view = view)
            onDispose {}
        }

        SideEffect {
            syncZenithInsetsAppearance(isDarkTheme = isDarkTheme, view = view)
        }

        androidx.compose.runtime.LaunchedEffect(appIcon) {
            updateAppIconAlias(appIcon)
        }

        var showRationaleDialog by rememberSaveable { mutableStateOf(false) }

        val permissionLauncher =
            rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts
                    .RequestPermission(),
            ) { isGranted ->
                if (!isGranted && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val canShowRationale =
                        androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        )
                    if (!canShowRationale) {
                        showRationaleDialog = true
                    }
                }
            }

        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val isGranted = appComponent.notificationPermissionManager.isPermissionGranted()
                if (!isGranted) {
                    permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        val isOfflineModeUserEnabled by appComponent.playerSettingsManager.isOfflineMode.collectAsState()
        val deviceCapabilities = com.pilldev.zenith.ui.compatibility.rememberPlatformDeviceCapabilities(
            isPowerSaveMode = isLowPerf,
            isOffline = isOfflineModeUserEnabled,
            isOfflineModeUserEnabled = isOfflineModeUserEnabled,
            notificationsGranted = appComponent.notificationPermissionManager.isPermissionGranted(),
        )

        androidx.compose.runtime.CompositionLocalProvider(
            com.pilldev.zenith.ui.haptic.LocalHapticManager provides appComponent.hapticFeedbackManager,
            com.pilldev.zenith.ui.permission.LocalNotificationPermissionManager provides appComponent.notificationPermissionManager,
            com.pilldev.zenith.ui.compatibility.LocalDeviceCapabilities provides deviceCapabilities,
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
                RootContent(
                    component = rootComponent,
                    modifier = Modifier.fillMaxSize(),
                )

                if (showRationaleDialog) {
                    com.pilldev.zenith.ui.components.NotificationPermissionRationaleDialog(
                        onConfirmSettings = {
                            showRationaleDialog = false
                            appComponent.notificationPermissionManager.openSystemNotificationSettings()
                        },
                        onDismiss = {
                            showRationaleDialog = false
                        },
                    )
                }
            }
        }
    }

    private fun setupSplashScreen(splashScreen: androidx.core.splashscreen.SplashScreen) {
        splashScreen.setKeepOnScreenCondition {
            !rootComponent.isReady.value
        }

        splashScreen.setOnExitAnimationListener { provider ->
            val interpolator = android.view.animation.PathInterpolator(0f, 0f, 0.2f, 1f)
            provider.iconView
                .animate()
                .scaleX(1.25f)
                .scaleY(1.25f)
                .alpha(0f)
                .setDuration(350L)
                .setInterpolator(interpolator)
                .start()

            provider.view
                .animate()
                .alpha(0f)
                .setDuration(350L)
                .setInterpolator(interpolator)
                .withEndAction { provider.remove() }
                .start()
        }
    }

    private fun updateAppIconAlias(appIcon: String) {
        val targetAlias = when (appIcon) {
            "primary_inverted" -> "PrimaryInverted"
            "secondary" -> "Secondary"
            "secondary_inverted" -> "SecondaryInverted"
            else -> "Primary"
        }
        val aliases = listOf("Primary", "PrimaryInverted", "Secondary", "SecondaryInverted")
        aliases.forEach { alias ->
            val componentName = android.content.ComponentName(packageName, "$packageName.MainActivity$alias")
            val state = if (alias == targetAlias) {
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (packageManager.getComponentEnabledSetting(componentName) != state) {
                packageManager.setComponentEnabledSetting(
                    componentName,
                    state,
                    android.content.pm.PackageManager.DONT_KILL_APP,
                )
            }
        }
    }

    public override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(powerSaveReceiver)
    }

    public override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
        handleNotificationIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme?.startsWith("com.googleusercontent.apps.") == true) {
            rootComponent.handleOAuthResponse(data.toString())
        }
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent != null) {
            val animeId =
                intent
                    .getIntExtra(com.pilldev.zenith.domain.model.NotificationActions.EXTRA_MEDIA_ID, -1)
                    .takeIf { it > 0 }
            val episode =
                intent
                    .getIntExtra(com.pilldev.zenith.domain.model.NotificationActions.EXTRA_EPISODE_NUMBER, -1)
                    .takeIf { it > 0 }
            val title = intent.getStringExtra(com.pilldev.zenith.domain.model.NotificationActions.EXTRA_ANIME_TITLE)
            rootComponent.handleNotification(
                action = intent.action,
                animeId = animeId,
                episodeNumber = episode,
                title = title,
            )
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        val uriString = intent.dataString ?: return
        if (uri.scheme == "zenith") {
            rootComponent.handleDeepLink(uriString)
        } else if (intent.action == Intent.ACTION_VIEW && !uri.scheme.orEmpty().startsWith("com.googleusercontent.apps.")) {
            val isMediaScheme = uri.scheme in setOf("content", "file", "http", "https")
            val isMediaMime = intent.type?.startsWith("video/") == true || intent.type?.startsWith("audio/") == true
            if (isMediaScheme || isMediaMime) {
                val displayName =
                    if (uri.scheme == "content") {
                        runCatching {
                            contentResolver
                                .query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                                ?.use { cursor ->
                                    if (cursor.moveToFirst()) {
                                        cursor.getString(cursor.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME))
                                    } else {
                                        null
                                    }
                                }
                        }.getOrNull()
                    } else {
                        null
                    } ?: uri.lastPathSegment ?: "Media"
                rootComponent.navigateToPlayer(
                    animeId = 0,
                    animeName = displayName,
                    videoUrl = uriString,
                )
            }
        }
    }
}
