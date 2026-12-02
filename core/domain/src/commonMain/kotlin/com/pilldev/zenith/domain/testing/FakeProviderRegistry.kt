package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.model.ProviderAvailability
import com.pilldev.zenith.domain.model.toProviderAvailability
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeProviderRegistry(
    initialProviders: List<ZenithProvider> = emptyList(),
) : ProviderRegistry {
    private val _providers = MutableStateFlow<ImmutableList<ZenithProvider>>(initialProviders.toImmutableList())
    override val providers: StateFlow<ImmutableList<ZenithProvider>> = _providers.asStateFlow()

    private val _availability = MutableStateFlow(initialProviders.toProviderAvailability())
    override val availability: StateFlow<ProviderAvailability> = _availability.asStateFlow()

    override fun getProvider(id: ProviderId): ZenithProvider? = _providers.value.firstOrNull { it.manifest.id == id }

    override suspend fun register(provider: ZenithProvider) {
        val updated = (_providers.value.filterNot { it.manifest.id == provider.manifest.id } + provider).toImmutableList()
        _providers.value = updated
        _availability.value = updated.toProviderAvailability()
    }

    override suspend fun unregister(id: ProviderId) {
        val updated = _providers.value.filterNot { it.manifest.id == id }.toImmutableList()
        _providers.value = updated
        _availability.value = updated.toProviderAvailability()
    }
}
