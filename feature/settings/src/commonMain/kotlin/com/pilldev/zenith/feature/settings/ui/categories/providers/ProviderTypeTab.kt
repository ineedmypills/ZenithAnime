package com.pilldev.zenith.feature.settings.ui.categories.providers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import zenith.core.ui.generated.resources.Res
import zenith.core.ui.generated.resources.provider_tab_balancers
import zenith.core.ui.generated.resources.provider_tab_catalog
import zenith.core.ui.generated.resources.provider_tab_posters
import zenith.core.ui.generated.resources.provider_tab_streaming
import zenith.core.ui.generated.resources.provider_tab_subtitles
import zenith.core.ui.generated.resources.provider_tab_sync
import zenith.core.ui.generated.resources.provider_tab_timecodes
import zenith.core.ui.generated.resources.provider_tab_torrents

public enum class ProviderTypeTab(
    public val titleRes: StringResource,
    public val icon: ImageVector,
    public val selectedIcon: ImageVector,
) {
    CATALOG(Res.string.provider_tab_catalog, Icons.Outlined.AutoStories, Icons.Filled.AutoStories),
    STREAMING(Res.string.provider_tab_streaming, Icons.Outlined.Movie, Icons.Filled.Movie),
    TORRENTS(Res.string.provider_tab_torrents, Icons.Outlined.CloudDownload, Icons.Filled.CloudDownload),
    SUBTITLES(Res.string.provider_tab_subtitles, Icons.Outlined.Subtitles, Icons.Filled.Subtitles),
    POSTERS(Res.string.provider_tab_posters, Icons.Outlined.Image, Icons.Filled.Image),
    TIMECODES(Res.string.provider_tab_timecodes, Icons.Outlined.Timer, Icons.Filled.Timer),
    BALANCER(Res.string.provider_tab_balancers, Icons.Outlined.Tune, Icons.Filled.Tune),
    SYNC(Res.string.provider_tab_sync, Icons.Outlined.Sync, Icons.Filled.Sync),
}
