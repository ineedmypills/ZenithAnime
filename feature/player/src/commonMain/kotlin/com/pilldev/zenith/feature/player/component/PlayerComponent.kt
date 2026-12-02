package com.pilldev.zenith.feature.player.component

import com.arkivanov.decompose.router.slot.ChildSlot
import com.arkivanov.decompose.value.Value
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.feature.player.store.PlayerStore
import kotlinx.coroutines.flow.Flow

public interface PlayerComponent {
    public val models: Value<PlayerStore.State>
    public val labels: Flow<PlayerStore.Label>
    public val player: ZenithPlayer
    public val playerSettingsManager: PlayerSettingsRepository

    public val settingsDialogSlot: Value<ChildSlot<*, SettingsDialogChild>>
    public val episodeDialogSlot: Value<ChildSlot<*, EpisodeDialogChild>>

    public fun onOpenSettingsDialog()

    public fun onDismissSettingsDialog()

    public fun onOpenEpisodeDialog()

    public fun onDismissEpisodeDialog()

    public fun onIntent(intent: PlayerStore.Intent)

    public sealed interface SettingsDialogChild {
        public data object Settings : SettingsDialogChild
    }

    public sealed interface EpisodeDialogChild {
        public data object Episode : EpisodeDialogChild
    }
}
