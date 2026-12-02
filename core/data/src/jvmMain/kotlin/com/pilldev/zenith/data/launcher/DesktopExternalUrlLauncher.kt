package com.pilldev.zenith.data.launcher

import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.service.ExternalUrlLauncher
import java.awt.Desktop
import java.net.URI

public class DesktopExternalUrlLauncher : ExternalUrlLauncher {
    override fun openUrl(url: String) {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            try {
                Desktop.getDesktop().browse(URI(url))
            } catch (e: Exception) {
                Logger.withTag("ExternalUrlLauncher").e(e) { "Failed to browse external url: $url" }
            }
        }
    }
}
