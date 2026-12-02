package com.pilldev.zenith.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pilldev.zenith.domain.model.DarkModeConfig
import com.pilldev.zenith.domain.model.ThemeMode
import com.pilldev.zenith.feature.player.ui.PlayerContent
import com.pilldev.zenith.ui.theme.LocalBlurEnabled
import com.pilldev.zenith.ui.theme.LocalBlurSettings
import com.pilldev.zenith.ui.theme.LocalDynamicIconColorEnabled
import com.pilldev.zenith.ui.theme.LocalIsAmoledMode
import com.pilldev.zenith.ui.theme.LocalIsDarkTheme
import com.pilldev.zenith.ui.theme.LocalIsImmersiveEnabled
import com.pilldev.zenith.ui.theme.LocalIsLowPerf
import com.pilldev.zenith.ui.theme.ZenithTheme

@Composable
public fun RootPlayerContent(
    child: RootComponent.Child.Player,
    component: RootComponent,
    modifier: Modifier = Modifier,
) {
    val playerBody: @Composable () -> Unit = {
        PlayerContent(
            component = child.component,
            animeId = child.animeId,
            animeName = child.animeName,
            russianName = child.russianName,
            episodeNumber = child.initialEpisode,
            kind = child.kind,
            status = child.status,
            totalEpisodes = child.totalEpisodes,
            episodesAired = child.episodesAired,
            onBack = { component.onBack() },
            isTestMode = child.isTestMode,
            videoUrl = child.videoUrl,
            onOpenStore = { component.navigateToProviderSettings("community") },
            modifier = modifier,
        )
    }

    if (LocalIsDarkTheme.current) {
        playerBody()
    } else {
        val blurSettings = LocalBlurSettings.current
        ZenithTheme(
            darkModeConfig = DarkModeConfig.DARK,
            themeMode = if (LocalIsImmersiveEnabled.current) ThemeMode.EXPRESSIVE else ThemeMode.STANDARD,
            amoledMode = LocalIsAmoledMode.current,
            isImmersiveEnabled = LocalIsImmersiveEnabled.current,
            isBlurEnabled = LocalBlurEnabled.current,
            isBlurPanelsEnabled = blurSettings.panels,
            isBlurCardsEnabled = blurSettings.cards,
            isBlurDetailsEnabled = blurSettings.details,
            isDynamicIconColorEnabled = LocalDynamicIconColorEnabled.current,
            isLowPerf = LocalIsLowPerf.current,
            content = playerBody,
        )
    }
}
