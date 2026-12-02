package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeProviderSettingsRepository : ProviderSettingsRepository {
    private val storage = mutableMapOf<Pair<ProviderId, String>, MutableStateFlow<String?>>()

    override fun getSetting(
        providerId: ProviderId,
        key: String,
        defaultValue: String?,
    ): String? = storage[providerId to key]?.value ?: defaultValue

    override fun setSetting(
        providerId: ProviderId,
        key: String,
        value: String?,
    ) {
        val flow = storage.getOrPut(providerId to key) { MutableStateFlow(value) }
        flow.value = value
    }

    override fun observeSetting(
        providerId: ProviderId,
        key: String,
        defaultValue: String?,
    ): Flow<String?> {
        val flow = storage.getOrPut(providerId to key) { MutableStateFlow(defaultValue) }
        return flow.asStateFlow()
    }

    public fun clear() {
        storage.clear()
    }
}
