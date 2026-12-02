package com.pilldev.zenith.data.launcher

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.service.ExternalUrlLauncher

public class AndroidExternalUrlLauncher(
    private val context: Context,
) : ExternalUrlLauncher {
    override fun openUrl(url: String) {
        try {
            val intent =
                Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        } catch (e: Exception) {
            Logger.withTag("ExternalUrlLauncher").e(e) { "Failed to open external url: $url" }
        }
    }
}
