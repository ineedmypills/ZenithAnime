package com.pilldev.zenith.data.preferences

import androidx.datastore.core.DataStore
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.AppPreferences
import com.pilldev.zenith.domain.repository.AppDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

public class DataStorePreferencesStore(
    private val dataStore: DataStore<AppPreferences>,
    private val applicationScope: CoroutineScope,
    private val appDispatchers: AppDispatchers,
    public var onMutated: () -> Unit = {},
) : PreferencesStore {
    private val logger = Logger.withTag("DataStorePreferencesStore")
    private val _preferences = MutableStateFlow(AppPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val lock = Any()
    private val mutationDispatcher = appDispatchers.io.limitedParallelism(1)
    private var inFlightMutations: Int = 0
    private var lastEmittedPrefs: AppPreferences? = null

    init {
        applicationScope.launch(appDispatchers.io) {
            dataStore.data
                .catch { e ->
                    if (e is CancellationException) throw e
                    logger.w(e) { "Failed to read AppPreferences from DataStore" }
                }.collect { prefs ->
                    synchronized(lock) {
                        lastEmittedPrefs = prefs
                        if (inFlightMutations == 0) {
                            _preferences.value = prefs
                        }
                    }
                }
        }
    }

    override fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        synchronized(lock) {
            _preferences.value = transform(_preferences.value)
            inFlightMutations++
        }
        applicationScope.launch(mutationDispatcher) {
            try {
                dataStore.updateData { current -> transform(current) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.w(e) { "Failed to persist AppPreferences to DataStore" }
            } finally {
                synchronized(lock) {
                    inFlightMutations--
                    if (inFlightMutations == 0) {
                        lastEmittedPrefs?.let { persisted ->
                            _preferences.value = persisted
                        }
                    }
                }
            }
            onMutated()
        }
    }
}
