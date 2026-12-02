package com.pilldev.zenith.data.launcher

import android.content.ComponentName
import android.content.pm.PackageManager
import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.PlatformContext
import com.pilldev.zenith.domain.service.LauncherIconManager

public class AndroidLauncherIconManager(
    private val context: PlatformContext,
) : LauncherIconManager {
    override fun updateLauncherIcon(iconName: String) {
        val pm = context.packageManager
        val packageName = context.packageName

        val aliases = listOf("Primary", "PrimaryInverted", "Secondary", "SecondaryInverted")
        val targetAlias =
            when (iconName) {
                "primary" -> "Primary"
                "primary_inverted" -> "PrimaryInverted"
                "secondary" -> "Secondary"
                "secondary_inverted" -> "SecondaryInverted"
                else -> "Primary"
            }

        aliases.forEach { alias ->
            val componentName = ComponentName(packageName, "$packageName.MainActivity$alias")
            val state =
                if (alias == targetAlias) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }

            try {
                pm.setComponentEnabledSetting(componentName, state, PackageManager.DONT_KILL_APP)
            } catch (e: Exception) {
                Logger.e(e) { "AndroidLauncherIconManager: Error changing launcher icon alias $alias" }
            }
        }
    }
}
