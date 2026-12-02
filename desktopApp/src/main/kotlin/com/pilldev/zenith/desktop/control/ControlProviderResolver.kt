package com.pilldev.zenith.desktop.control

import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.PosterSourceProvider
import com.pilldev.zenith.provider.SkipTimingsProvider
import com.pilldev.zenith.provider.SubtitleSourceProvider
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

internal class ControlProviderResolver(
    private val providerRegistry: ProviderRegistry,
) {
    suspend fun resolve(params: JsonObject): JsonObject {
        val providerIdStr = requireNotNull(params["providerId"]?.jsonPrimitive?.content) { "Missing 'providerId'" }
        val id = ProviderId(providerIdStr)
        val rawProvider = requireNotNull(providerRegistry.getProvider(id)) {
            "Media provider '$providerIdStr' not registered"
        }

        val animeId = params["animeId"]?.jsonPrimitive?.intOrNull ?: 54856
        val title = params["title"]?.jsonPrimitive?.content ?: params["query"]?.jsonPrimitive?.content ?: "Horimiya"
        val mediaRef = MediaRef(MediaId(animeId.toString()), title = title)

        val supportedCapabilities = getSupportedCapabilities(rawProvider, id)
        val requestedCapStr = params["capability"]?.jsonPrimitive?.content?.trim()

        return if (requestedCapStr != null) {
            resolveExplicitCapability(
                requestedCapStr = requestedCapStr,
                rawProvider = rawProvider,
                id = id,
                providerIdStr = providerIdStr,
                animeId = animeId,
                mediaRef = mediaRef,
                title = title,
                supportedCapabilities = supportedCapabilities,
            )
        } else {
            resolveAllCapabilities(
                rawProvider = rawProvider,
                id = id,
                providerIdStr = providerIdStr,
                animeId = animeId,
                mediaRef = mediaRef,
                title = title,
                supportedCapabilities = supportedCapabilities,
            )
        }
    }

    private suspend fun resolveExplicitCapability(
        requestedCapStr: String,
        rawProvider: ZenithProvider,
        id: ProviderId,
        providerIdStr: String,
        animeId: Int,
        mediaRef: MediaRef,
        title: String,
        supportedCapabilities: List<ProviderCapability>,
    ): JsonObject {
        val targetCap = ProviderCapability.entries.firstOrNull {
            it.name.equals(requestedCapStr, ignoreCase = true) ||
                it.name.replace("_", "").equals(requestedCapStr.replace("_", ""), ignoreCase = true)
        }
        if (targetCap == null || targetCap !in supportedCapabilities) {
            return buildJsonObject {
                put("providerId", JsonPrimitive(providerIdStr))
                put("type", JsonPrimitive(requestedCapStr))
                put("status", JsonPrimitive("failure"))
                put("error", JsonPrimitive("Capability '$requestedCapStr' not supported by provider '$providerIdStr'"))
            }
        }
        return resolveCapability(targetCap, rawProvider, id, providerIdStr, animeId, mediaRef, title)
            ?: buildJsonObject {
                put("providerId", JsonPrimitive(providerIdStr))
                put("type", JsonPrimitive(targetCap.name))
                put("status", JsonPrimitive("failure"))
                put("error", JsonPrimitive("Provider does not implement $targetCap interface"))
            }
    }

    private suspend fun resolveAllCapabilities(
        rawProvider: ZenithProvider,
        id: ProviderId,
        providerIdStr: String,
        animeId: Int,
        mediaRef: MediaRef,
        title: String,
        supportedCapabilities: List<ProviderCapability>,
    ): JsonObject {
        val results = coroutineScope {
            supportedCapabilities
                .map { cap ->
                    async {
                        resolveCapability(cap, rawProvider, id, providerIdStr, animeId, mediaRef, title)
                            ?.let { cap.name to it }
                    }
                }.awaitAll()
                .filterNotNull()
                .toMap()
        }

        if (results.isEmpty()) {
            return buildJsonObject {
                put("providerId", JsonPrimitive(providerIdStr))
                put("type", JsonPrimitive("GENERIC"))
                put("status", JsonPrimitive("success"))
            }
        }

        if (results.size == 1) {
            return results.values.first()
        }

        val allSuccess = results.values.all { it["status"]?.jsonPrimitive?.content == "success" }
        return buildJsonObject {
            put("providerId", JsonPrimitive(providerIdStr))
            put("type", JsonPrimitive("MULTI"))
            put("status", JsonPrimitive(if (allSuccess) "success" else "failure"))
            put("capabilities", buildJsonArray { results.values.forEach { add(it) } })
            put("results", buildJsonObject { results.forEach { (name, obj) -> put(name, obj) } })
        }
    }

    private fun getSupportedCapabilities(
        rawProvider: ZenithProvider,
        id: ProviderId,
    ): List<ProviderCapability> {
        val declared = rawProvider.manifest.capabilities.toList()
        if (declared.isNotEmpty()) return declared
        return listOfNotNull(
            ProviderCapability.MEDIA_SOURCE.takeIf {
                rawProvider is MediaSourceProvider || providerRegistry.getMediaProvider(id) != null
            },
            ProviderCapability.TORRENT_SOURCE.takeIf {
                rawProvider is TorrentSourceProvider || providerRegistry.getTorrentProvider(id) != null
            },
            ProviderCapability.CATALOG.takeIf { rawProvider is CatalogProvider || providerRegistry.getCatalogProvider(id) != null },
            ProviderCapability.SKIP_TIMINGS.takeIf {
                rawProvider is SkipTimingsProvider || providerRegistry.getSkipProvider(id) != null
            },
            ProviderCapability.SUBTITLES.takeIf {
                rawProvider is SubtitleSourceProvider || providerRegistry.getSubtitleProvider(id) != null
            },
            ProviderCapability.POSTER_SOURCE.takeIf {
                rawProvider is PosterSourceProvider || providerRegistry.getPosterProvider(id) != null
            },
            ProviderCapability.IMPORT.takeIf { rawProvider is ImportProvider },
        )
    }

    private suspend fun resolveCapability(
        capability: ProviderCapability,
        rawProvider: ZenithProvider,
        id: ProviderId,
        providerIdStr: String,
        animeId: Int,
        mediaRef: MediaRef,
        title: String,
    ): JsonObject? =
        try {
            dispatchCapability(capability, rawProvider, id, providerIdStr, animeId, mediaRef, title)
        } catch (e: CancellationException) {
            throw e
        } catch (expectedException: Exception) {
            buildJsonObject {
                put("providerId", JsonPrimitive(providerIdStr))
                put("type", JsonPrimitive(capability.name))
                put("status", JsonPrimitive("failure"))
                put("error", JsonPrimitive(expectedException.message ?: "Capability resolution failed"))
            }
        }

    private suspend fun dispatchCapability(
        capability: ProviderCapability,
        rawProvider: ZenithProvider,
        id: ProviderId,
        providerIdStr: String,
        animeId: Int,
        mediaRef: MediaRef,
        title: String,
    ): JsonObject? =
        when (capability) {
            ProviderCapability.MEDIA_SOURCE ->
                (providerRegistry.getMediaProvider(id) ?: rawProvider as? MediaSourceProvider)
                    ?.let { ControlCapabilityResolvers.resolveMedia(it, providerIdStr, animeId, mediaRef) }
            ProviderCapability.TORRENT_SOURCE ->
                (providerRegistry.getTorrentProvider(id) ?: rawProvider as? TorrentSourceProvider)
                    ?.let { ControlCapabilityResolvers.resolveTorrent(it, providerIdStr, mediaRef) }
            ProviderCapability.CATALOG ->
                (providerRegistry.getCatalogProvider(id) ?: rawProvider as? CatalogProvider)
                    ?.let { ControlCapabilityResolvers.resolveCatalog(it, providerIdStr, title) }
            ProviderCapability.SKIP_TIMINGS ->
                (providerRegistry.getSkipProvider(id) ?: rawProvider as? SkipTimingsProvider)
                    ?.let { ControlCapabilityResolvers.resolveSkip(it, providerIdStr, mediaRef) }
            ProviderCapability.SUBTITLES ->
                (providerRegistry.getSubtitleProvider(id) ?: rawProvider as? SubtitleSourceProvider)
                    ?.let { ControlCapabilityResolvers.resolveSubtitle(it, providerIdStr, title) }
            ProviderCapability.POSTER_SOURCE ->
                (providerRegistry.getPosterProvider(id) ?: rawProvider as? PosterSourceProvider)
                    ?.let { ControlCapabilityResolvers.resolvePoster(it, providerIdStr, mediaRef) }
            ProviderCapability.IMPORT ->
                (rawProvider as? ImportProvider)?.let {
                    buildJsonObject {
                        put("providerId", JsonPrimitive(providerIdStr))
                        put("type", JsonPrimitive("IMPORT"))
                        put("status", JsonPrimitive("success"))
                        put("supportedExtensionsCount", JsonPrimitive(it.supportedExtensions.size))
                    }
                }
            ProviderCapability.TRACKER,
            ProviderCapability.STREAM_EXTRACTOR,
            ProviderCapability.BALANCER,
            ProviderCapability.UNKNOWN -> null
        }
}
