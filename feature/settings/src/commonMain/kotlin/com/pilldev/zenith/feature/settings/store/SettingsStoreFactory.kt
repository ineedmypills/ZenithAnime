package com.pilldev.zenith.feature.settings.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import com.pilldev.zenith.domain.model.ConnectivityResult
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.AuthRepository
import com.pilldev.zenith.domain.repository.DriveSyncRepository
import com.pilldev.zenith.domain.repository.NetworkDiagnosticsRepository
import com.pilldev.zenith.domain.repository.PlayerSettingsRepository
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject

public class SettingsStoreFactoryDependencies
    @Inject
    constructor(
        public val storeFactory: StoreFactory,
        public val playerSettingsManager: PlayerSettingsRepository,
        public val authManager: AuthRepository,
        public val googleDriveManager: DriveSyncRepository,
        public val networkDiagnosticsManager: NetworkDiagnosticsRepository,
        public val appDispatchers: AppDispatchers,
    )

public class SettingsStoreFactory
    @Inject
    constructor(
        private val deps: SettingsStoreFactoryDependencies,
    ) {
        public fun create(): SettingsStore =
            object :
                SettingsStore,
                Store<SettingsStore.Intent, SettingsStore.State, SettingsStore.Label> by deps.storeFactory.create(
                    name = "SettingsStore",
                    initialState = SettingsStore.State(),
                    bootstrapper = SimpleBootstrapper(Unit),
                    executorFactory = { ExecutorImpl(deps) },
                    reducer = ReducerImpl,
                ) {}

        private sealed interface Message {
            data class SetGoogleLoggedIn(
                val isLoggedIn: Boolean,
            ) : Message

            data class SetGoogleUserInfo(
                val name: String?,
                val avatar: String?,
            ) : Message

            data class SetLastSyncTime(
                val time: Long,
            ) : Message

            data class SetProviderStatus(
                val providerId: String,
                val result: ConnectivityResult,
            ) : Message

            data class SetLoading(
                val isLoading: Boolean,
            ) : Message

            data class SetError(
                val error: String?,
            ) : Message
        }

        private class ExecutorImpl(
            private val deps: SettingsStoreFactoryDependencies,
        ) : CoroutineExecutor<SettingsStore.Intent, Unit, SettingsStore.State, Message, SettingsStore.Label>() {
            override fun executeAction(action: Unit) {
                loadProfiles()
            }

            override fun executeIntent(intent: SettingsStore.Intent) {
                when (intent) {
                    is SettingsStore.Intent.LoadProfiles -> loadProfiles()
                    is SettingsStore.Intent.LogoutGoogle -> logoutGoogle()
                    is SettingsStore.Intent.SyncNow -> syncNow()
                    is SettingsStore.Intent.RestoreSettingsFromDrive -> restoreSettings()
                    is SettingsStore.Intent.HandleGoogleAuth -> handleGoogleAuth(intent.responseUrl)
                    is SettingsStore.Intent.CheckProviderStatus -> checkProviderStatus(intent.providerId, intent.url)
                }
            }

            private fun loadProfiles() {
                scope.launch {
                    val isLoggedIn = withContext(deps.appDispatchers.io) { deps.authManager.isGoogleLoggedIn() }
                    dispatch(Message.SetGoogleLoggedIn(isLoggedIn))
                    if (isLoggedIn) {
                        val name = withContext(deps.appDispatchers.io) { deps.authManager.getGoogleName() }
                        val avatar = withContext(deps.appDispatchers.io) { deps.authManager.getGoogleAvatar() }
                        dispatch(Message.SetGoogleUserInfo(name, avatar))
                    }
                }
            }

            private fun checkProviderStatus(
                providerId: String,
                url: String,
            ) {
                scope.launch {
                    withContext(deps.appDispatchers.io) {
                        deps.networkDiagnosticsManager.checkProviderStatus(providerId, url)
                    }
                    val status = deps.networkDiagnosticsManager.providerStatuses.value[providerId] ?: ConnectivityResult.Idle
                    dispatch(Message.SetProviderStatus(providerId, status))
                }
            }

            private fun syncNow() {
                scope.launch {
                    withContext(deps.appDispatchers.main) {
                        dispatch(Message.SetLoading(true))
                    }
                    val syncResult =
                        withContext(deps.appDispatchers.io) {
                            deps.googleDriveManager.syncBundle()
                        }
                    withContext(deps.appDispatchers.main) {
                        if (syncResult is arrow.core.Either.Right) {
                            val now = kotlin.time.Clock.System
                                .now()
                                .toEpochMilliseconds()
                            dispatch(Message.SetLastSyncTime(now))
                            publish(SettingsStore.Label.ShowMessage("Резервная копия Google Drive успешно синхронизирована"))
                        } else {
                            val timeOk = withContext(deps.appDispatchers.io) { deps.googleDriveManager.checkTimeSync() }
                            if (!timeOk) {
                                publish(SettingsStore.Label.ShowMessage("Синхронизация приостановлена: проверьте точность системного времени"))
                            } else {
                                publish(
                                    SettingsStore.Label.ShowMessage(
                                        (syncResult as? arrow.core.Either.Left)?.value?.message
                                            ?: "Ошибка синхронизации Google Drive",
                                    ),
                                )
                            }
                        }
                        dispatch(Message.SetLoading(false))
                    }
                }
            }

            private fun restoreSettings() {
                scope.launch {
                    withContext(deps.appDispatchers.main) {
                        dispatch(Message.SetLoading(true))
                    }
                    val syncResult =
                        withContext(deps.appDispatchers.io) {
                            deps.googleDriveManager.syncBundle()
                        }
                    withContext(deps.appDispatchers.main) {
                        if (syncResult is arrow.core.Either.Right) {
                            publish(SettingsStore.Label.ShowMessage("Данные успешно восстановлены из Google Drive"))
                        } else {
                            publish(
                                SettingsStore.Label.ShowMessage(
                                    (syncResult as? arrow.core.Either.Left)?.value?.message
                                        ?: "Ошибка восстановления из Google Drive",
                                ),
                            )
                        }
                        dispatch(Message.SetLoading(false))
                    }
                }
            }

            private fun logoutGoogle() {
                scope.launch {
                    withContext(deps.appDispatchers.io) { deps.authManager.logoutGoogle() }
                    withContext(deps.appDispatchers.main) {
                        dispatch(Message.SetGoogleLoggedIn(false))
                        publish(SettingsStore.Label.ShowMessage("Вышли из Google Drive"))
                    }
                }
            }

            private fun handleGoogleAuth(responseUrl: String?) {
                scope.launch {
                    if (responseUrl == null) {
                        withContext(deps.appDispatchers.main) {
                            publish(SettingsStore.Label.ShowMessage("Ошибка авторизации"))
                        }
                        return@launch
                    }
                    withContext(deps.appDispatchers.main) {
                        dispatch(Message.SetLoading(true))
                    }
                    val success =
                        withContext(
                            deps.appDispatchers.io,
                        ) { deps.googleDriveManager.handleAuthorizationResponse(responseUrl) }
                    if (success) {
                        loadProfiles()
                        val syncResult = withContext(deps.appDispatchers.io) {
                            deps.googleDriveManager.syncBundle()
                        }
                        withContext(deps.appDispatchers.main) {
                            if (syncResult is arrow.core.Either.Right) {
                                publish(SettingsStore.Label.ShowMessage("Успешная авторизация и синхронизация Google Drive"))
                            } else {
                                publish(
                                    SettingsStore.Label.ShowMessage(
                                        (syncResult as? arrow.core.Either.Left)?.value?.message
                                            ?: "Успешная авторизация в Google Drive, но синхронизация не выполнена",
                                    ),
                                )
                            }
                            dispatch(Message.SetLoading(false))
                        }
                    } else {
                        withContext(deps.appDispatchers.main) {
                            publish(SettingsStore.Label.ShowMessage("Ошибка авторизации Google Drive"))
                            dispatch(Message.SetLoading(false))
                        }
                    }
                }
            }
        }

        private object ReducerImpl : Reducer<SettingsStore.State, Message> {
            override fun SettingsStore.State.reduce(msg: Message): SettingsStore.State =
                when (msg) {
                    is Message.SetGoogleLoggedIn -> copy(isGoogleLoggedIn = msg.isLoggedIn)
                    is Message.SetGoogleUserInfo -> copy(googleName = msg.name, googleAvatar = msg.avatar)
                    is Message.SetLastSyncTime -> copy(lastSyncTime = msg.time)
                    is Message.SetProviderStatus -> {
                        val newMap = providerStatuses.toMutableMap()
                        newMap[msg.providerId] = msg.result
                        copy(providerStatuses = newMap.toPersistentMap())
                    }

                    is Message.SetLoading -> copy(isLoading = msg.isLoading)
                    is Message.SetError -> copy(error = msg.error)
                }
        }
    }
