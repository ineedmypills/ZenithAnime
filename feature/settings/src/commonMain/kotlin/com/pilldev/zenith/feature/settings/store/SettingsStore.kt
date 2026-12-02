package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.core.store.Store
import com.pilldev.zenith.domain.model.ConnectivityResult
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf

public interface SettingsStore : Store<SettingsStore.Intent, SettingsStore.State, SettingsStore.Label> {
    public sealed interface Intent {
        public object LoadProfiles : Intent

        public object LogoutGoogle : Intent

        public object SyncNow : Intent

        public object RestoreSettingsFromDrive : Intent

        public data class HandleGoogleAuth(
            val responseUrl: String?,
        ) : Intent

        public data class CheckProviderStatus(
            val providerId: String,
            val url: String,
        ) : Intent
    }

    public data class State(
        val isGoogleLoggedIn: Boolean = false,
        val googleName: String? = null,
        val googleAvatar: String? = null,
        val lastSyncTime: Long = 0L,
        val providerStatuses: ImmutableMap<String, ConnectivityResult> = persistentMapOf(),
        val isLoading: Boolean = false,
        val error: String? = null,
    )

    public sealed interface Label {
        public data class ShowMessage(
            val message: String,
        ) : Label
    }
}
