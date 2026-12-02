package com.pilldev.zenith.desktop.control

import arrow.core.Either
import com.pilldev.zenith.desktop.di.DesktopApplicationComponent
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderCatalogIndex
import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import com.pilldev.zenith.domain.repository.ProviderCatalogRepository
import com.pilldev.zenith.domain.repository.ProviderLoader
import com.pilldev.zenith.domain.repository.ProviderRegistry
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

internal class ControlProviderManager(
    private val providerRegistry: ProviderRegistry,
    private val providerLoader: ProviderLoader,
    private val extensionRepoRepository: ExtensionRepoRepository,
    private val providerCatalogRepository: ProviderCatalogRepository,
) {
    constructor(component: DesktopApplicationComponent) : this(
        providerRegistry = component.providerRegistry,
        providerLoader = component.providerLoader,
        extensionRepoRepository = component.extensionRepoRepository,
        providerCatalogRepository = component.providerCatalogRepository,
    )

    suspend fun list(): JsonObject {
        val providers = providerRegistry.providers.value
        val installedPackages = providerLoader.inspectInstalledPackages().getOrNull() ?: emptyList()
        return buildJsonObject {
            put("count", JsonPrimitive(providers.size))
            put("sandboxState", JsonPrimitive(providerLoader.sandboxState.name))
            put("providers", buildProvidersJson(providers))
            put("installedPackages", buildInstalledPackagesJson(installedPackages))
        }
    }

    private fun buildProvidersJson(providers: List<com.pilldev.zenith.provider.ZenithProvider>) =
        buildJsonArray {
            for (p in providers) {
                add(
                    buildJsonObject {
                        put("id", JsonPrimitive(p.manifest.id.value))
                        put("name", JsonPrimitive(p.manifest.name))
                        put("version", JsonPrimitive(p.manifest.version))
                        put("description", JsonPrimitive(p.manifest.description))
                        p.manifest.icon?.let { put("icon", JsonPrimitive(it)) }
                        put(
                            "capabilities",
                            buildJsonArray {
                                p.manifest.capabilities.forEach { add(JsonPrimitive(it.name)) }
                            },
                        )
                    },
                )
            }
        }

    private fun buildInstalledPackagesJson(installedPackages: List<com.pilldev.zenith.domain.model.InstalledProviderPackage>) =
        buildJsonArray {
            for (pkg in installedPackages) {
                add(
                    buildJsonObject {
                        put("id", JsonPrimitive(pkg.manifest.id.value))
                        put("name", JsonPrimitive(pkg.manifest.name))
                        put("version", JsonPrimitive(pkg.manifest.version))
                        pkg.manifest.icon?.let { put("icon", JsonPrimitive(it)) }
                        put("modifiedAtMillis", JsonPrimitive(pkg.modifiedAtMillis))
                        put(
                            "capabilities",
                            buildJsonArray {
                                pkg.manifest.capabilities.forEach { add(JsonPrimitive(it.name)) }
                            },
                        )
                    },
                )
            }
        }

    suspend fun test(params: JsonObject): JsonObject {
        val providerId = requireStringParam(params, "providerId")
        val result = providerRegistry.testProvider(
            com.pilldev.zenith.provider.model
                .ProviderId(providerId)
        )
        return buildJsonObject {
            put("providerId", JsonPrimitive(providerId))
            when (result) {
                is com.pilldev.zenith.provider.model.ProviderTestResult.Success -> {
                    put("status", JsonPrimitive("success"))
                    put("message", JsonPrimitive(result.message))
                    put("latencyMs", JsonPrimitive(result.latencyMs))
                }
                is com.pilldev.zenith.provider.model.ProviderTestResult.Failure -> {
                    put("status", JsonPrimitive("failure"))
                    put("message", JsonPrimitive(result.error))
                }
                null -> {
                    put("status", JsonPrimitive("not_found"))
                    put("message", JsonPrimitive("Provider '$providerId' not found in registry"))
                }
            }
        }
    }

    suspend fun install(params: JsonObject): JsonObject {
        val url = requireStringParam(params, "url")
        val sha256 = (params["sha256"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: ""

        return when (val result = providerLoader.installFromUrl(url, sha256)) {
            is Either.Right -> {
                val provider = result.value
                buildJsonObject {
                    put("status", JsonPrimitive("installed"))
                    put("id", JsonPrimitive(provider.manifest.id.value))
                    put("name", JsonPrimitive(provider.manifest.name))
                    put("version", JsonPrimitive(provider.manifest.version))
                }
            }
            is Either.Left -> {
                buildJsonObject {
                    put("status", JsonPrimitive("error"))
                    put("error", JsonPrimitive(result.value.message))
                }
            }
        }
    }

    suspend fun listRepos(): JsonObject {
        val repos: List<String> = extensionRepoRepository.repositories.value
        return buildJsonObject {
            put("count", JsonPrimitive(repos.size))
            put(
                "repositories",
                buildJsonArray {
                    for (r in repos) {
                        add(JsonPrimitive(r))
                    }
                },
            )
        }
    }

    suspend fun addRepo(params: JsonObject): JsonObject {
        val url = requireStringParam(params, "url")
        val added = extensionRepoRepository.addRepository(url)
        return buildJsonObject {
            put("success", JsonPrimitive(added))
            put("url", JsonPrimitive(url))
        }
    }

    suspend fun fetchCatalog(params: JsonObject): JsonObject {
        val url = requireStringParam(params, "url")
        val result: Either<DomainError, ProviderCatalogIndex> = providerCatalogRepository.fetchCatalog(url)
        return when (result) {
            is Either.Right -> {
                val catalog = result.value
                buildJsonObject {
                    put("status", JsonPrimitive("ok"))
                    put("name", JsonPrimitive(catalog.name))
                    put("description", JsonPrimitive(catalog.description))
                    put("providersCount", JsonPrimitive(catalog.providers.size))
                    put("providers", buildCatalogProvidersJson(catalog.providers))
                }
            }
            is Either.Left -> {
                buildJsonObject {
                    put("status", JsonPrimitive("error"))
                    put("error", JsonPrimitive(result.value.message))
                }
            }
        }
    }

    private fun buildCatalogProvidersJson(providers: List<com.pilldev.zenith.domain.model.ProviderCatalogEntry>) =
        buildJsonArray {
            for (entry in providers) {
                add(
                    buildJsonObject {
                        put("id", JsonPrimitive(entry.id.value))
                        put("name", JsonPrimitive(entry.name))
                        put("version", JsonPrimitive(entry.version))
                        put("description", JsonPrimitive(entry.description))
                        val artifact = entry.artifactFor(providerLoader.platform)
                        if (artifact != null) {
                            put("artifactUrl", JsonPrimitive(artifact.url))
                            put("sha256", JsonPrimitive(artifact.sha256))
                        }
                    },
                )
            }
        }

    private fun requireStringParam(
        params: JsonObject,
        key: String,
    ): String =
        requireNotNull((params[key] as? JsonPrimitive)?.takeIf { it.isString }?.content) {
            "Missing '$key'"
        }
}
