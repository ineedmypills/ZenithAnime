package com.pilldev.zenith.data.repository

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.context.DefaultProviderContext
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.ProviderAvailability
import com.pilldev.zenith.domain.model.toProviderAvailability
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.domain.repository.ProviderSettingsRepository
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import io.ktor.client.HttpClient
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.tatarka.inject.annotations.Inject
import okio.FileSystem
import okio.Path

@AppScope
@Inject
public class DefaultProviderRegistry(
    initialProviders: List<ZenithProvider> = emptyList(),
    private val client: HttpClient? = null,
    private val settings: ProviderSettingsRepository? = null,
) : ProviderRegistry {
    private val logger = Logger.withTag("ProviderRegistry")
    private val mutex = Mutex()
    private val _providers =
        MutableStateFlow<ImmutableList<ZenithProvider>>(initialProviders.toImmutableList())
    override val providers: StateFlow<ImmutableList<ZenithProvider>> = _providers.asStateFlow()

    private val _availability =
        MutableStateFlow(initialProviders.toProviderAvailability())
    override val availability: StateFlow<ProviderAvailability> = _availability.asStateFlow()

    private val assetDirs = mutableMapOf<String, Path>()

    public fun registerAssetsDir(
        providerId: ProviderId,
        assetsDir: Path,
    ) {
        assetDirs[providerId.value] = assetsDir
    }

    override fun resolveAssetPath(
        providerId: ProviderId,
        relativePath: String,
    ): String? {
        if (!relativePath.startsWith("assets/") || ".." in relativePath || '\\' in relativePath) return null
        val fileName = relativePath.removePrefix("assets/")
        if (fileName.isBlank() || '/' in fileName) return null
        val lower = fileName.lowercase()
        if (!lower.endsWith(".svg") && !lower.endsWith(".png")) return null
        val dir = assetDirs[providerId.value] ?: return null
        val target = dir / fileName
        return if (FileSystem.SYSTEM.exists(target)) target.toString() else null
    }

    private fun createContext(provider: ZenithProvider): ProviderContext? {
        val httpClient = client ?: return null
        val providerSettings = settings ?: return null
        return DefaultProviderContext(
            providerId = provider.manifest.id,
            rawHttpClient = httpClient,
            settingsRepository = providerSettings,
            allowedHosts = provider.manifest.hosts,
        )
    }

    override fun findImportProvider(extension: String): ImportProvider? =
        importProviders().firstOrNull { provider ->
            provider.supportedExtensions.any { it.equals(extension, ignoreCase = true) }
        }

    override fun getProvider(id: ProviderId): ZenithProvider? =
        _providers.value.find {
            it.manifest.id == id ||
                it.manifest.id.value
                    .equals(id.value, ignoreCase = true) ||
                it.manifest.name.equals(id.value, ignoreCase = true)
        }

    override suspend fun register(provider: ZenithProvider) {
        var replacedProvider: ZenithProvider? = null
        mutex.withLock {
            val sameInstanceAlreadyRegistered = _providers.value.any { it === provider }
            if (sameInstanceAlreadyRegistered) return@withLock
            createContext(provider)?.let { context -> provider.initialize(context) }
            replacedProvider = _providers.value.firstOrNull {
                it.manifest.id == provider.manifest.id && it !== provider
            }
            _providers.update { current ->
                val next = (current.filterNot { it.manifest.id == provider.manifest.id } + provider).toImmutableList()
                _availability.value = next.toProviderAvailability()
                next
            }
        }
        logger.i { "Registered provider ${provider.manifest.name} (${provider.manifest.id.value}, total=${_providers.value.size})" }
        replacedProvider?.let { disposeProvider(it) }
    }

    override suspend fun unregister(id: ProviderId) {
        val removedProviders = mutex.withLock {
            val removed = _providers.value.filter { it.manifest.id == id }
            _providers.update { current ->
                val next = current.filterNot { it.manifest.id == id }.toImmutableList()
                _availability.value = next.toProviderAvailability()
                next
            }
            removed
        }
        logger.i { "Unregistered provider ${id.value} (remaining=${_providers.value.size})" }
        removedProviders.forEach { disposeProvider(it) }
    }

    private suspend fun disposeProvider(provider: ZenithProvider) {
        try {
            provider.dispose()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.e(e) { "Provider ${provider.manifest.id.value} failed to dispose cleanly" }
        }
    }

    override suspend fun testProvider(id: ProviderId): ProviderTestResult? {
        val provider = getProvider(id) ?: return null
        val context = createContext(provider)
        if (context != null) {
            return try {
                provider.test(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ProviderTestResult.Failure(e.message ?: "Test failed")
            }
        }

        val fallbackClient = HttpClient()
        val fallbackContext =
            run {
                val dummySettings =
                    object : ProviderSettingsRepository {
                        override fun getSetting(
                            providerId: ProviderId,
                            key: String,
                            defaultValue: String?,
                        ): String? = defaultValue

                        override fun setSetting(
                            providerId: ProviderId,
                            key: String,
                            value: String?,
                        ) {}

                        override fun observeSetting(
                            providerId: ProviderId,
                            key: String,
                            defaultValue: String?,
                        ): kotlinx.coroutines.flow.Flow<String?> = kotlinx.coroutines.flow.flowOf(defaultValue)
                    }
                DefaultProviderContext(provider.manifest.id, fallbackClient, dummySettings, allowedHosts = provider.manifest.hosts)
            }
        return try {
            provider.test(fallbackContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ProviderTestResult.Failure(e.message ?: "Test failed")
        } finally {
            fallbackContext.httpClient.close()
            fallbackClient.close()
        }
    }

    override suspend fun executeProviderAction(
        id: ProviderId,
        actionId: String
    ): ProviderResult<String>? {
        val provider = getProvider(id) ?: return null
        val context = createContext(provider) ?: return ProviderResult.Failure("Provider context is unavailable")
        return try {
            provider.executeAction(actionId, context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ProviderResult.Failure(e.message ?: "Action execution failed", e)
        }
    }
}
