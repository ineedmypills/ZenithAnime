package com.pilldev.zenith.navigation

import com.arkivanov.decompose.ComponentContext
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import me.tatarka.inject.annotations.Assisted
import me.tatarka.inject.annotations.Inject

public interface WebAuthComponent {
    public val url: String
    public val providerId: String

    public fun onSessionCaptured(
        session: String,
        data: String,
        ssl: String,
        guid: String,
    )

    public fun onAuthSuccess()
}

public class DefaultWebAuthComponent
    @Inject
    constructor(
        @Assisted componentContext: ComponentContext,
        @Assisted override val url: String,
        @Assisted override val providerId: String,
        @Assisted private val onAuthSuccessCallback: () -> Unit,
        private val playerSettingsManager: PlayerSettingsRepository,
    ) : WebAuthComponent,
        ComponentContext by componentContext {
        override fun onSessionCaptured(
            session: String,
            data: String,
            ssl: String,
            guid: String,
        ) {
            playerSettingsManager.toggleTorrentSource(providerId, true)
            onAuthSuccessCallback()
        }

        override fun onAuthSuccess() {
            onAuthSuccessCallback()
        }
    }
