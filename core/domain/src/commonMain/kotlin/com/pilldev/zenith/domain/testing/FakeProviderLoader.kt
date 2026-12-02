package com.pilldev.zenith.domain.testing

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.model.ProviderPlatform
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderId

public class FakeProviderLoader(
    public val installedProviders: MutableList<ZenithProvider> = mutableListOf(),
    public val packageArchives: MutableList<ProviderPackageArchive> = mutableListOf(),
    public var installResultProvider: ((String) -> ZenithProvider)? = null,
    public var packageInstallResultProvider: ((ProviderId) -> ZenithProvider)? = null,
    override val platform: ProviderPlatform = ProviderPlatform.DESKTOP,
    override val sandboxState: ProviderSandboxState = ProviderSandboxState.AVAILABLE,
    public val installedPackages: MutableList<InstalledProviderPackage> = mutableListOf(),
) : ProviderLoader {
    private val _installingIds = kotlinx.coroutines.flow.MutableStateFlow<Set<ProviderId>>(emptySet())
    override val installingIds: kotlinx.coroutines.flow.StateFlow<Set<ProviderId>> = _installingIds

    override fun launchInstall(
        downloadUrl: String,
        sha256: String,
        providerId: ProviderId,
        onResult: ((Either<DomainError, ZenithProvider>) -> Unit)?,
    ) {
        val provider = installResultProvider?.invoke(downloadUrl)
            ?: installedProviders.firstOrNull { it.manifest.id == providerId }
            ?: installedProviders.firstOrNull()
        val result = provider?.right()
            ?: DomainError.Storage("No provider configured in FakeProviderLoader").left()
        onResult?.invoke(result)
    }

    override suspend fun loadInstalled(): List<ZenithProvider> = installedProviders.toList()

    override suspend fun inspectInstalledPackages(): Either<DomainError, List<InstalledProviderPackage>> =
        (installedPackages + installedProviders.map { InstalledProviderPackage(it.manifest, 0L) })
            .distinctBy { it.manifest.id }
            .right()

    override suspend fun exportInstalledPackages(): Either<DomainError, List<ProviderPackageArchive>> = packageArchives.toList().right()

    override suspend fun installPackageArchive(
        expectedProviderId: ProviderId,
        bytes: ByteArray,
        sha256: String,
    ): Either<DomainError, ZenithProvider> {
        val provider = packageInstallResultProvider?.invoke(expectedProviderId)
            ?: installedProviders.firstOrNull { it.manifest.id == expectedProviderId }
        return provider?.right()
            ?: DomainError.Storage("No provider configured in FakeProviderLoader").left()
    }

    override suspend fun installFromUrl(
        downloadUrl: String,
        sha256: String,
    ): Either<DomainError, ZenithProvider> {
        val provider = installResultProvider?.invoke(downloadUrl)
            ?: installedProviders.firstOrNull()
        return provider?.right()
            ?: DomainError.Storage("No provider configured in FakeProviderLoader").left()
    }

    override suspend fun uninstall(id: ProviderId): Either<DomainError, Unit> {
        installedProviders.removeAll { it.manifest.id == id }
        installedPackages.removeAll { it.manifest.id == id }
        return Unit.right()
    }
}
