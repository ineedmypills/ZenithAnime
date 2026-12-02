package com.pilldev.zenith.domain.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.InstalledProviderPackage
import com.pilldev.zenith.domain.model.ProviderPackageArchive
import com.pilldev.zenith.domain.model.ProviderPlatform
import com.pilldev.zenith.domain.model.ProviderSandboxState
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.ProviderId

public interface ProviderLoader {
    public val platform: ProviderPlatform

    public val sandboxState: ProviderSandboxState

    public val installingIds: kotlinx.coroutines.flow.StateFlow<Set<ProviderId>>

    public suspend fun loadInstalled(): List<ZenithProvider>

    public suspend fun inspectInstalledPackages(): Either<DomainError, List<InstalledProviderPackage>>

    public suspend fun exportInstalledPackages(): Either<DomainError, List<ProviderPackageArchive>>

    public suspend fun installPackageArchive(
        expectedProviderId: ProviderId,
        bytes: ByteArray,
        sha256: String,
    ): Either<DomainError, ZenithProvider>

    public suspend fun installFromUrl(
        downloadUrl: String,
        sha256: String,
    ): Either<DomainError, ZenithProvider>

    public fun launchInstall(
        downloadUrl: String,
        sha256: String,
        providerId: ProviderId,
        onResult: ((Either<DomainError, ZenithProvider>) -> Unit)? = null,
    )

    public suspend fun uninstall(id: ProviderId): Either<DomainError, Unit>
}
