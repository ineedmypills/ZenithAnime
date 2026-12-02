package com.pilldev.zenith.navigation

import co.touchlab.kermit.Logger
import io.ktor.http.decodeURLQueryComponent
import me.tatarka.inject.annotations.Inject

public sealed interface DeepLinkTarget {
    public data class AnimeDetails(
        val animeId: Int,
        val episode: Int? = null,
    ) : DeepLinkTarget

    public data class Player(
        val animeId: Int? = null,
        val animeName: String = "",
        val russianName: String? = null,
        val episodeNumber: Int = 1,
        val videoUrl: String? = null,
    ) : DeepLinkTarget

    public data class AddRepository(
        val url: String,
    ) : DeepLinkTarget

    public data class Search(
        val query: String = "",
    ) : DeepLinkTarget

    public data class MainTab(
        val tab: MainComponent.Tab,
    ) : DeepLinkTarget

    public data object Unknown : DeepLinkTarget
}

public interface DeepLinkRouter {
    public fun parse(uriString: String): DeepLinkTarget

    public fun parseCliArgs(args: Array<String>): DeepLinkTarget?

    public fun route(
        target: DeepLinkTarget,
        rootComponent: RootComponent,
        onAddRepository: ((String) -> Unit)? = null,
    ): Boolean

    public fun route(
        uriString: String,
        rootComponent: RootComponent,
        onAddRepository: ((String) -> Unit)? = null,
    ): Boolean
}

@Inject
public class DefaultDeepLinkRouter : DeepLinkRouter {
    private val logger = Logger.withTag("DeepLinkRouter")

    override fun parse(uriString: String): DeepLinkTarget {
        val trimmed = uriString.trim().trim('"', '\'')
        if (!trimmed.startsWith("zenith://", ignoreCase = true) && !trimmed.startsWith("zenith:", ignoreCase = true)) {
            return DeepLinkTarget.Unknown
        }

        val afterScheme = if (trimmed.startsWith("zenith://", ignoreCase = true)) {
            trimmed.substring("zenith://".length)
        } else {
            trimmed.substring("zenith:".length).trimStart('/')
        }

        val pathAndQuery = afterScheme.split('?', limit = 2)
        val path = pathAndQuery.getOrNull(0)?.trim('/') ?: return DeepLinkTarget.Unknown
        val queryMap = parseQuery(pathAndQuery.getOrNull(1))

        val lowerPath = path.lowercase()

        return when {
            lowerPath.startsWith("anime/") || lowerPath == "anime" -> {
                parseAnimeDetails(path, queryMap)
            }
            lowerPath == "player" || lowerPath.startsWith("player/") -> {
                parsePlayer(path, queryMap)
            }
            lowerPath == "repo/add" || lowerPath.startsWith("repo/add/") -> {
                parseAddRepository(path, queryMap)
            }
            lowerPath == "search" || lowerPath.startsWith("search/") -> {
                parseSearch(path, queryMap)
            }
            lowerPath == "bookmarks" -> {
                DeepLinkTarget.MainTab(MainComponent.Tab.BOOKMARKS)
            }
            lowerPath == "settings" -> {
                DeepLinkTarget.MainTab(MainComponent.Tab.SETTINGS)
            }
            lowerPath == "home" -> {
                DeepLinkTarget.MainTab(MainComponent.Tab.HOME)
            }
            else -> DeepLinkTarget.Unknown
        }
    }

    override fun parseCliArgs(args: Array<String>): DeepLinkTarget? {
        for (i in args.indices) {
            val arg = args[i].trim().trim('"', '\'')
            if (arg.startsWith("zenith://", ignoreCase = true) || arg.startsWith("zenith:", ignoreCase = true)) {
                val parsed = parse(arg)
                if (parsed !is DeepLinkTarget.Unknown) return parsed
            }
            if ((arg == "--deep-link" || arg == "--uri" || arg == "-u") && i + 1 < args.size) {
                val parsed = parse(args[i + 1])
                if (parsed !is DeepLinkTarget.Unknown) return parsed
            }
            if (arg.startsWith("--deep-link=") || arg.startsWith("--uri=")) {
                val raw = arg.substringAfter('=')
                val parsed = parse(raw)
                if (parsed !is DeepLinkTarget.Unknown) return parsed
            }
            if (!arg.startsWith("-") && isDirectMediaArg(arg)) {
                val title = arg
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .substringBefore('?')
                    .ifBlank { "Media" }
                return DeepLinkTarget.Player(
                    animeId = 0,
                    animeName = title,
                    videoUrl = arg,
                )
            }
        }
        return null
    }

    private fun isDirectMediaArg(arg: String): Boolean {
        val lower = arg.lowercase()
        if (lower.startsWith("file://") || lower.startsWith("rtsp://") || lower.startsWith("magnet:")) return true
        val ext = lower.substringBefore('?').substringAfterLast('.', "")
        return ext in setOf("mp4", "mkv", "avi", "webm", "mov", "m4v", "flv", "ts", "m3u8", "mp3", "flac", "ogg", "wav", "opus", "aac")
    }

    override fun route(
        target: DeepLinkTarget,
        rootComponent: RootComponent,
        onAddRepository: ((String) -> Unit)?,
    ): Boolean {
        logger.i { "Routing deep link target: $target" }
        return when (target) {
            is DeepLinkTarget.AnimeDetails -> {
                val ep = target.episode
                if (ep != null && ep > 0) {
                    rootComponent.navigateToPlayer(
                        animeId = target.animeId,
                        animeName = "",
                        russianName = null,
                        initialEpisode = ep,
                        kind = null,
                        status = null,
                        totalEpisodes = 0,
                        episodesAired = null,
                        isTestMode = false,
                    )
                } else {
                    rootComponent.navigateToDetails(
                        animeId = target.animeId,
                        transitionKey = null,
                        previewPoster = null,
                        previewName = null,
                    )
                }
                true
            }
            is DeepLinkTarget.Player -> {
                val syntheticId = target.animeId
                    ?: ((target.videoUrl?.hashCode() ?: 0).let { if (it <= 0) (it and 0x7FFFFFFF) + 1 else it })
                rootComponent.navigateToPlayer(
                    animeId = syntheticId,
                    animeName = target.animeName,
                    russianName = target.russianName,
                    initialEpisode = target.episodeNumber,
                    kind = null,
                    status = null,
                    totalEpisodes = 0,
                    episodesAired = null,
                    isTestMode = false,
                    videoUrl = target.videoUrl,
                )
                true
            }
            is DeepLinkTarget.AddRepository -> {
                onAddRepository?.invoke(target.url)
                rootComponent.navigateToProviderSettings("community")
                true
            }
            is DeepLinkTarget.Search -> {
                rootComponent.navigateToMain(MainComponent.Tab.SEARCH)
                if (target.query.isNotBlank()) {
                    val active = rootComponent.childStack.value.active.instance
                    if (active is RootComponent.Child.Main) {
                        val activeTab = active.component.childStack.value.active.instance
                        if (activeTab is MainComponent.Child.Search) {
                            activeTab.component.onIntent(
                                com.pilldev.zenith.feature.search.store.SearchStore.Intent
                                    .Search(target.query),
                            )
                        }
                    }
                }
                true
            }
            is DeepLinkTarget.MainTab -> {
                rootComponent.navigateToMain(target.tab)
                true
            }
            DeepLinkTarget.Unknown -> false
        }
    }

    override fun route(
        uriString: String,
        rootComponent: RootComponent,
        onAddRepository: ((String) -> Unit)?,
    ): Boolean {
        val target = parse(uriString)
        return route(target, rootComponent, onAddRepository)
    }

    private fun parseAnimeDetails(
        path: String,
        query: Map<String, String>,
    ): DeepLinkTarget {
        val pathWithoutPrefix = if (path.startsWith("anime/", ignoreCase = true)) {
            path.substring("anime/".length)
        } else if (path.equals("anime", ignoreCase = true)) {
            ""
        } else {
            path
        }
        val segments = pathWithoutPrefix.trim('/').split('/').filter { it.isNotBlank() }
        val idStr = segments.firstOrNull() ?: query["id"] ?: ""
        val animeId = idStr.toIntOrNull()?.takeIf { it > 0 } ?: return DeepLinkTarget.Unknown
        val pathEpisode = if (segments.size >= 2) {
            if (segments[1].equals("episode", ignoreCase = true)) {
                segments.getOrNull(2)?.toIntOrNull()
            } else {
                segments[1].toIntOrNull()
            }
        } else {
            null
        }
        val episode = (query["episode"]?.toIntOrNull() ?: pathEpisode)?.takeIf { it > 0 }
        return DeepLinkTarget.AnimeDetails(animeId = animeId, episode = episode)
    }

    private fun parsePlayer(
        path: String,
        query: Map<String, String>,
    ): DeepLinkTarget {
        val videoUrl = query["url"]?.takeIf { it.isNotBlank() }
        val queryId = query["id"]?.toIntOrNull()?.takeIf { it > 0 }
        val pathWithoutPrefix = if (path.startsWith("player/", ignoreCase = true)) {
            path.substring("player/".length)
        } else if (path.equals("player", ignoreCase = true)) {
            ""
        } else {
            path
        }
        val segments = pathWithoutPrefix.trim('/').split('/').filter { it.isNotBlank() }
        val pathId = segments.firstOrNull()?.toIntOrNull()?.takeIf { it > 0 }
        val animeId = queryId ?: pathId
        val pathEpisode = if (segments.size >= 2) {
            if (segments[1].equals("episode", ignoreCase = true)) {
                segments.getOrNull(2)?.toIntOrNull()
            } else {
                segments[1].toIntOrNull()
            }
        } else {
            null
        }
        val episodeNumber = query["episode"]?.toIntOrNull()?.takeIf { it > 0 } ?: pathEpisode ?: 1
        val animeName = query["title"] ?: query["name"] ?: ""
        val russianName = query["russian"] ?: query["russianname"]

        if (videoUrl == null && animeId == null) {
            return DeepLinkTarget.Unknown
        }

        return DeepLinkTarget.Player(
            animeId = animeId,
            animeName = animeName,
            russianName = russianName,
            episodeNumber = episodeNumber,
            videoUrl = videoUrl,
        )
    }

    private fun parseAddRepository(
        path: String,
        query: Map<String, String>
    ): DeepLinkTarget {
        val targetUrl = query["url"] ?: if (path.startsWith("repo/add/", ignoreCase = true)) {
            val encoded = path.substring("repo/add/".length).trim()
            runCatching { encoded.decodeURLQueryComponent(plusIsSpace = true) }.getOrDefault(encoded)
        } else {
            null
        }

        if (targetUrl == null) return DeepLinkTarget.Unknown
        val trimmedUrl = targetUrl.trim()
        if (!trimmedUrl.startsWith("http://", ignoreCase = true) && !trimmedUrl.startsWith("https://", ignoreCase = true)) {
            return DeepLinkTarget.Unknown
        }

        return DeepLinkTarget.AddRepository(trimmedUrl)
    }

    private fun parseSearch(
        path: String,
        query: Map<String, String>
    ): DeepLinkTarget {
        val queryParam = query["q"] ?: query["query"]
        val searchTerm = if (!queryParam.isNullOrBlank()) {
            queryParam
        } else if (path.startsWith("search/", ignoreCase = true)) {
            val raw = path.substring("search/".length).trim()
            runCatching { raw.decodeURLQueryComponent(plusIsSpace = true) }.getOrDefault(raw)
        } else {
            ""
        }
        return DeepLinkTarget.Search(searchTerm)
    }

    private fun parseQuery(queryString: String?): Map<String, String> {
        if (queryString.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        for (pair in queryString.split('&')) {
            val parts = pair.split('=', limit = 2)
            if (parts.isNotEmpty()) {
                val key = parts[0].trim().lowercase()
                val rawValue = parts.getOrNull(1)?.trim() ?: ""
                val decoded = runCatching { rawValue.decodeURLQueryComponent(plusIsSpace = true) }.getOrDefault(rawValue)
                result[key] = decoded
            }
        }
        return result
    }
}
