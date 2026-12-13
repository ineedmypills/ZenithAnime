package com.pilldev.zenith.data.quickjs

import arrow.core.Either
import com.pilldev.zenith.data.loader.DefaultProviderWorkerBroker
import com.pilldev.zenith.data.loader.ZpkPackageParser
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.testing.FakeProviderSettingsRepository
import com.pilldev.zenith.provider.BalancerProvider
import com.pilldev.zenith.provider.CatalogProvider
import com.pilldev.zenith.provider.DefaultStreamExtractorRegistry
import com.pilldev.zenith.provider.ImportProvider
import com.pilldev.zenith.provider.MediaSourceProvider
import com.pilldev.zenith.provider.PosterSourceProvider
import com.pilldev.zenith.provider.SkipTimingsProvider
import com.pilldev.zenith.provider.StreamExtractorProvider
import com.pilldev.zenith.provider.SubtitleSourceProvider
import com.pilldev.zenith.provider.TorrentSourceProvider
import com.pilldev.zenith.provider.TrackerProvider
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.context.ProviderContext
import com.pilldev.zenith.provider.model.MediaId
import com.pilldev.zenith.provider.model.MediaRef
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderResult
import com.pilldev.zenith.provider.model.ProviderTestResult
import com.pilldev.zenith.provider.model.UserMediaStatus
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assume.assumeTrue
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Opt-in live JVM QuickJS verification harness for all packaged `.zpk` providers.
 *
 * Skipped during normal offline `./gradlew test` runs to keep CI deterministic.
 * Enable via:
 *   ./gradlew :core:data:jvmTest --tests "*LiveProvidersQuickJsHarnessTest" \
 *     -Dzenith.live.providers=true \
 *     -Dzenith.providers.dist.dir=/path/to/zenith-providers/build/distributions
 */
class LiveProvidersQuickJsHarnessTest {
    @Serializable
    data class CheckResult(
        val name: String,
        val status: String,
        val latencyMs: Long,
        val summary: String,
    )

    @Serializable
    data class ProviderReport(
        val id: String,
        val name: String,
        val version: String,
        val capabilities: List<String>,
        val checks: List<CheckResult>,
    )

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    private val sampleMediaRef = MediaRef(
        id = MediaId("52991"),
        externalIds = mapOf(
            ProviderId("shikimori") to "52991",
            ProviderId("mal") to "52991",
            ProviderId("anilist") to "154587",
            ProviderId("imdb") to "tt22248376",
            ProviderId("tmdb") to "209867",
            ProviderId("kinopoisk") to "5377959",
        ),
        title = "Sousou no Frieren",
        alternateTitles = listOf(
            "Frieren: Beyond Journey's End",
            "Провожающая в последний путь Фрирен",
            "葬送のフリーレン",
        ),
    )

    private val noOpProviderContext = object : ProviderContext {
        override val httpClient: HttpClient
            get() = error("Direct Kotlin ProviderContext.httpClient is unused for QuickJS workers")

        override fun getSetting(key: String): String? = null

        override fun setSetting(
            key: String,
            value: String?
        ) = Unit

        override suspend fun getEffectiveMirror(): String = ""

        override suspend fun resolveStream(
            url: String,
            referer: String?
        ) = ProviderResult.Failure("No-op context")
    }

    @Test
    fun probeAllPackagedProvidersLiveInQuickJs() =
        runBlocking {
            val enabled = System.getProperty("zenith.live.providers") == "true" ||
                System.getenv("ZENITH_LIVE_PROVIDERS") == "1"
            assumeTrue("Set -Dzenith.live.providers=true or ZENITH_LIVE_PROVIDERS=1 to run live provider tests", enabled)

            val distDirPath = System.getProperty("zenith.providers.dist.dir")
                ?: System.getenv("ZENITH_PROVIDERS_DIST_DIR")
                ?: "/home/pilldev/PhpstormProjects/zenith-providers/build/distributions"
            val distDir = File(distDirPath)
            assertTrue(distDir.isDirectory, "Providers dist directory not found: $distDirPath")

            val filterSet = (System.getProperty("zenith.live.provider.filter") ?: System.getenv("ZENITH_LIVE_PROVIDER_FILTER"))
                ?.split(",")
                ?.map { it.trim().lowercase() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                .orEmpty()

            val zpkFiles = distDir
                .listFiles { f -> f.isFile && f.name.endsWith(".zpk") }
                ?.sortedBy { it.name }
                .orEmpty()
            assertTrue(zpkFiles.isNotEmpty(), "No .zpk files found in $distDirPath")

            val engine = OkHttp.create {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(20, TimeUnit.SECONDS)
                    writeTimeout(15, TimeUnit.SECONDS)
                    followRedirects(true)
                }
            }
            val probeClient = HttpClient(engine) {
                expectSuccess = false
            }
            val settingsRepo = FakeProviderSettingsRepository()
            seedEnvSettings(settingsRepo)

            val jvmDispatchers = object : AppDispatchers {
                override val main: CoroutineDispatcher = Dispatchers.Default
                override val io: CoroutineDispatcher = Dispatchers.IO
                override val default: CoroutineDispatcher = Dispatchers.Default
                override val unconfined: CoroutineDispatcher = Dispatchers.Unconfined
            }
            val pool = DefaultQuickJsRuntimePool(
                appDispatchers = jvmDispatchers,
                config = QuickJsPoolConfig(
                    memoryLimitBytes = 64L * 1024L * 1024L,
                    defaultTimeoutMillis = 25_000L,
                    idleTimeoutMillis = 60_000L,
                    reapIntervalMillis = 0L,
                ),
            )
            val parser = ZpkPackageParser(FileSystem.SYSTEM)
            val extractorRegistry = DefaultStreamExtractorRegistry()
            val loadedProviders = mutableListOf<Pair<PluginManifest, ZenithProvider>>()
            val reports = mutableListOf<ProviderReport>()

            try {
                // Pass 1: Load all providers & register stream extractors so cross-provider extraction works live
                for (zpk in zpkFiles) {
                    val parsed = when (val r = parser.parse(zpk.toOkioPath(), preferAndroidDex = false)) {
                        is Either.Left -> {
                            reports += ProviderReport(
                                id = zpk.nameWithoutExtension,
                                name = zpk.name,
                                version = "?",
                                capabilities = emptyList(),
                                checks = listOf(CheckResult("parseZpk", "FAIL", 0, r.value.message)),
                            )
                            continue
                        }
                        is Either.Right -> r.value
                    }

                    val manifest = parsed.manifest
                    val matchesFilter = filterSet.isEmpty() ||
                        manifest.id.value.lowercase() in filterSet ||
                        zpk.nameWithoutExtension.lowercase() in filterSet
                    val isExtractor = ProviderCapability.STREAM_EXTRACTOR in manifest.capabilities
                    if (!matchesFilter && !isExtractor) continue

                    val jsCode = parsed.binaryBytes.decodeToString()
                    val broker = DefaultProviderWorkerBroker(
                        manifest = manifest,
                        engine = engine,
                        settingsRepository = settingsRepo,
                        streamExtractorRegistry = extractorRegistry,
                    )
                    val provider = QuickJsProviderClient.create(
                        manifest = manifest,
                        jsCode = jsCode,
                        pool = pool,
                        broker = broker,
                        defaultLocale = "ru",
                    )
                    if (isExtractor && provider is StreamExtractorProvider) {
                        extractorRegistry.registerAll(provider.streamExtractors())
                    }
                    loadedProviders += manifest to provider
                }

                // Pass 2: Probe every matching provider
                for ((manifest, provider) in loadedProviders) {
                    if (filterSet.isNotEmpty() && manifest.id.value.lowercase() !in filterSet) {
                        continue
                    }

                    val checks = mutableListOf<CheckResult>()
                    val caps = manifest.capabilities

                    try {
                        // 1. test()
                        checks += runCheck("test") {
                            when (val res = provider.test(noOpProviderContext)) {
                                is ProviderTestResult.Success -> "PASS" to "${res.message} (${res.latencyMs}ms)"
                                is ProviderTestResult.Failure -> "FAIL" to res.error
                            }
                        }

                        // 2. probeStatus()
                        checks += runCheck("probeStatus") {
                            when (val res = provider.probeStatus(noOpProviderContext)) {
                                is ProviderResult.Success -> {
                                    val st = res.data
                                    val status = if (st.status.equals("OK", ignoreCase = true) || st.status.equals("ONLINE", ignoreCase = true)) "PASS" else "WARN"
                                    status to "status=${st.status} details=${st.details}"
                                }
                                is ProviderResult.Failure -> "FAIL" to res.message
                            }
                        }

                        // 3. CATALOG
                        if (ProviderCapability.CATALOG in caps && provider is CatalogProvider) {
                            checks += runCheck("catalog.getHomeSections") {
                                when (val res = provider.getHomeSections()) {
                                    is ProviderResult.Success -> {
                                        val count = res.data.size
                                        val totalItems = res.data.sumOf { it.items.size }
                                        (if (count > 0 && totalItems > 0) "PASS" else "WARN") to
                                            "sections=$count totalItems=$totalItems"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }

                            checks += runCheck("catalog.getFilters") {
                                when (val res = provider.getFilters()) {
                                    is ProviderResult.Success -> "PASS" to "groups=${res.data.size}"
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }

                            var firstCatalogRef: MediaRef? = null
                            checks += runCheck("catalog.search") {
                                when (val res = provider.search("Frieren", 1, 10, emptyMap())) {
                                    is ProviderResult.Success -> {
                                        val items = res.data.items
                                        val first = items.firstOrNull()
                                        if (first != null) {
                                            firstCatalogRef = first.mediaRef
                                        }
                                        (if (items.isNotEmpty()) "PASS" else "WARN") to
                                            "items=${items.size} first=${first?.title ?: "none"} (id=${first?.mediaRef?.id?.value})"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }

                            val refForDetails = firstCatalogRef ?: sampleMediaRef
                            checks += runCheck("catalog.getDetails") {
                                when (val res = provider.getDetails(refForDetails)) {
                                    is ProviderResult.Success -> "PASS" to "title=${res.data.title} episodes=${res.data.episodesCount} poster=${res.data.posterUrl != null}"
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }

                            checks += runCheck("catalog.getRelated") {
                                when (val res = provider.getRelated(refForDetails)) {
                                    is ProviderResult.Success -> "PASS" to "related=${res.data.size}"
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }
                        }

                        // 4. MEDIA_SOURCE
                        if (ProviderCapability.MEDIA_SOURCE in caps && provider is MediaSourceProvider) {
                            var firstEpisode: com.pilldev.zenith.provider.model.ProviderEpisode? = null
                            checks += runCheck("media.getSources") {
                                when (val res = provider.getSources(sampleMediaRef)) {
                                    is ProviderResult.Success -> {
                                        val sources = res.data
                                        val epCount = sources.sumOf { it.episodes.size }
                                        firstEpisode = sources.firstNotNullOfOrNull { it.episodes.firstOrNull() }
                                        (if (sources.isNotEmpty() && epCount > 0) "PASS" else "WARN") to
                                            "sources=${sources.size} episodes=$epCount firstSource=${sources.firstOrNull()?.name}"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }

                            val ep = firstEpisode
                            if (ep != null) {
                                var firstStream: com.pilldev.zenith.provider.model.ProviderMediaStream? = null
                                checks += runCheck("media.resolveStream") {
                                    when (val res = provider.resolveStream(ep)) {
                                        is ProviderResult.Success -> {
                                            var streams = res.data
                                            val candidate = streams.firstOrNull()
                                            val isDirect = candidate != null &&
                                                (
                                                    candidate.isHls ||
                                                        candidate.url.contains(".m3u8", ignoreCase = true) ||
                                                        candidate.url.contains(".mp4", ignoreCase = true) ||
                                                        candidate.url.contains(".mpd", ignoreCase = true)
                                                )
                                            if (!isDirect && candidate != null) {
                                                val extracted = extractorRegistry.extract(
                                                    candidate.url,
                                                    candidate.headers["Referer"] ?: candidate.headers["referer"],
                                                    null,
                                                )
                                                if (extracted is ProviderResult.Success && extracted.data.isNotEmpty()) {
                                                    streams = extracted.data
                                                }
                                            }
                                            firstStream = streams.firstOrNull()
                                            (if (streams.isNotEmpty()) "PASS" else "WARN") to
                                                "streams=${streams.size} qualities=${streams.map { it.quality }} firstUrl=${firstStream?.url?.take(120)}"
                                        }
                                        is ProviderResult.Failure -> "FAIL" to res.message
                                    }
                                }

                                val stream = firstStream
                                if (stream != null) {
                                    checks += runCheck("media.httpProbeStream") {
                                        probeStreamUrl(probeClient, stream.url, stream.headers)
                                    }
                                }
                            }
                        }

                        // 5. POSTER_SOURCE
                        if (ProviderCapability.POSTER_SOURCE in caps && provider is PosterSourceProvider) {
                            checks += runCheck("poster.getPoster") {
                                when (val res = provider.getPoster(sampleMediaRef)) {
                                    is ProviderResult.Success -> {
                                        val url = res.data
                                        (if (!url.isNullOrBlank()) "PASS" else "WARN") to "url=${url ?: "null"}"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }
                        }

                        // 6. TORRENT_SOURCE
                        if (ProviderCapability.TORRENT_SOURCE in caps && provider is TorrentSourceProvider) {
                            checks += runCheck("torrent.search") {
                                when (val res = provider.search(sampleMediaRef)) {
                                    is ProviderResult.Success -> {
                                        val first = res.data.firstOrNull()
                                        (if (res.data.isNotEmpty()) "PASS" else "WARN") to
                                            "torrents=${res.data.size} first=${first?.title?.take(80)} seeders=${first?.seeders} magnet=${!first?.magnetUri.isNullOrBlank()} hash=${!first?.infoHash.isNullOrBlank()}"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }
                        }

                        // 7. SKIP_TIMINGS
                        if (ProviderCapability.SKIP_TIMINGS in caps && provider is SkipTimingsProvider) {
                            checks += runCheck("skip.getSkipTimes") {
                                when (val res = provider.getSkipTimes(sampleMediaRef, 1, 1440.0, null)) {
                                    is ProviderResult.Success -> {
                                        (if (res.data.isNotEmpty()) "PASS" else "WARN") to
                                            "intervals=${res.data.size} types=${res.data.map { "${it.skipType}:${it.startTime}-${it.endTime}" }}"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }
                        }

                        // 8. SUBTITLES
                        if (ProviderCapability.SUBTITLES in caps && provider is SubtitleSourceProvider) {
                            var firstSub: com.pilldev.zenith.provider.model.ProviderSubtitle? = null
                            checks += runCheck("subtitles.search") {
                                when (val res = provider.searchSubtitles("Frieren", "ru,en", 1, 1)) {
                                    is ProviderResult.Success -> {
                                        firstSub = res.data.firstOrNull()
                                        (if (res.data.isNotEmpty()) "PASS" else "WARN") to
                                            "subtitles=${res.data.size} first=${firstSub?.language}:${firstSub?.releaseName?.take(60)} fileId=${firstSub?.fileId} url=${firstSub?.directUrl?.take(80)}"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }

                            val fid = firstSub?.fileId
                            if (fid != null && fid > 0L) {
                                checks += runCheck("subtitles.getDownloadLink") {
                                    when (val res = provider.getDownloadLink(fid)) {
                                        is ProviderResult.Success -> (if (!res.data.isNullOrBlank()) "PASS" else "WARN") to "link=${res.data?.take(100)}"
                                        is ProviderResult.Failure -> "FAIL" to res.message
                                    }
                                }
                            }
                        }

                        // 9. STREAM_EXTRACTOR
                        if (ProviderCapability.STREAM_EXTRACTOR in caps && provider is StreamExtractorProvider) {
                            var extractors: List<com.pilldev.zenith.provider.StreamExtractor> = emptyList()
                            checks += runCheck("extractor.list") {
                                extractors = provider.streamExtractors()
                                (if (extractors.isNotEmpty()) "PASS" else "FAIL") to
                                    "count=${extractors.size} names=${extractors.map { it.name }}"
                            }
                            if (manifest.id.value == "kodik" && extractors.isNotEmpty()) {
                                val testKodikUrl = "https://kodikplayer.com/season/94795/d5a209e95d68094e346175d7357ef0c7/720p?translations=false&only_episode=true&only_season=true&episode=1"
                                var extractedStream: com.pilldev.zenith.provider.model.ProviderMediaStream? = null
                                checks += runCheck("extractor.extractLive") {
                                    when (val res = extractors.first().extract(testKodikUrl, "https://kodikplayer.com/", null)) {
                                        is ProviderResult.Success -> {
                                            extractedStream = res.data.firstOrNull()
                                            (if (res.data.isNotEmpty()) "PASS" else "FAIL") to
                                                "streams=${res.data.size} qualities=${res.data.map { it.quality }} firstUrl=${extractedStream?.url?.take(100)}"
                                        }
                                        is ProviderResult.Failure -> "FAIL" to res.message
                                    }
                                }
                                val st = extractedStream
                                if (st != null) {
                                    checks += runCheck("extractor.httpProbeStream") {
                                        probeStreamUrl(probeClient, st.url, st.headers)
                                    }
                                }
                            }
                        }

                        // 10. BALANCER
                        if (ProviderCapability.BALANCER in caps && provider is BalancerProvider) {
                            checks += runCheck("balancer.resolveTranslations") {
                                val inputs = listOf("AniLIBRIA", "Studio Band", "SHIZA Project", "Crunchyroll")
                                when (val res = provider.resolveTranslations(inputs)) {
                                    is ProviderResult.Success -> {
                                        (if (res.data.isNotEmpty()) "PASS" else "WARN") to
                                            "resolved=${res.data.size}/${inputs.size} keys=${res.data.keys}"
                                    }
                                    is ProviderResult.Failure -> "FAIL" to res.message
                                }
                            }
                        }

                        // 11. IMPORT
                        if (ProviderCapability.IMPORT in caps && provider is ImportProvider) {
                            checks += runCheck("import.metadata") {
                                val exts = provider.supportedExtensions
                                val instr = provider.instructions
                                (if (exts.isNotEmpty()) "PASS" else "WARN") to
                                    "extensions=$exts instructions=${instr.size}"
                            }
                            checks += runCheck("import.parseBackup") {
                                val sampleCsv = "name,status,score,episodes\nSousou no Frieren,watching,10,12\n".encodeToByteArray()
                                when (val res = provider.parseBackup(sampleCsv)) {
                                    is ProviderResult.Success -> "PASS" to "source=${res.data.sourceName} entries=${res.data.entries.size}"
                                    is ProviderResult.Failure -> "WARN" to "rejected sample CSV cleanly: ${res.message}"
                                }
                            }
                        }

                        // 12. TRACKER (unauthenticated check)
                        if (ProviderCapability.TRACKER in caps && provider is TrackerProvider) {
                            checks += runCheck("tracker.unauthSyncStatus") {
                                when (val res = provider.syncStatus(sampleMediaRef, UserMediaStatus.WATCHING)) {
                                    is ProviderResult.Success -> "PASS" to "synced (token present)"
                                    is ProviderResult.Failure -> "PASS" to "graceful auth failure: ${res.message}"
                                }
                            }
                        }
                    } finally {
                        // Keep stream extractor providers alive until the end of the run
                        if (ProviderCapability.STREAM_EXTRACTOR !in caps) {
                            provider.dispose()
                        }
                    }

                    reports += ProviderReport(
                        id = manifest.id.value,
                        name = manifest.name,
                        version = manifest.version,
                        capabilities = caps.map { it.name },
                        checks = checks,
                    )
                }
            } finally {
                loadedProviders.forEach { (_, p) -> runCatching { p.dispose() }.let { } }
                pool.close()
                probeClient.close()
            }

            val jsonText = prettyJson.encodeToString(reports)
            val outPath = System.getProperty("zenith.live.report.out")
                ?: System.getenv("ZENITH_LIVE_REPORT_OUT")
            if (!outPath.isNullOrBlank()) {
                File(outPath).apply {
                    parentFile?.mkdirs()
                    writeText(jsonText)
                }
            }

            println("================ LIVE PROVIDERS QUICKJS REPORT ================")
            for (rep in reports) {
                val fails = rep.checks.count { it.status == "FAIL" }
                val warns = rep.checks.count { it.status == "WARN" }
                val passes = rep.checks.count { it.status == "PASS" }
                println("[${rep.id}] (${rep.capabilities.joinToString(",")}) -> PASS=$passes WARN=$warns FAIL=$fails")
                for (c in rep.checks) {
                    println("   - ${c.status.padEnd(4)} ${c.name} (${c.latencyMs}ms): ${c.summary}")
                }
            }
            println("===============================================================")
        }

    private suspend fun runCheck(
        name: String,
        timeoutMs: Long = 28_000L,
        block: suspend () -> Pair<String, String>,
    ): CheckResult {
        val start = System.currentTimeMillis()
        return try {
            val outcome = withTimeoutOrNull(timeoutMs) { block() }
            val elapsed = System.currentTimeMillis() - start
            if (outcome == null) {
                CheckResult(name, "FAIL", elapsed, "Timed out after ${timeoutMs}ms")
            } else {
                CheckResult(name, outcome.first, elapsed, outcome.second)
            }
        } catch (t: Throwable) {
            val elapsed = System.currentTimeMillis() - start
            CheckResult(name, "FAIL", elapsed, "${t::class.simpleName}: ${t.message}")
        }
    }

    private suspend fun probeStreamUrl(
        client: HttpClient,
        url: String,
        headers: Map<String, String>,
    ): Pair<String, String> {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return "FAIL" to "Invalid stream URL scheme: $url"
        }
        val isHlsUrl = url.contains(".m3u8", ignoreCase = true)
        val response = client.get(url) {
            headers.forEach { (k, v) -> header(k, v) }
            if (!isHlsUrl && headers.keys.none { it.equals(HttpHeaders.Range, ignoreCase = true) }) {
                header(HttpHeaders.Range, "bytes=0-1023")
            }
        }
        val code = response.status.value
        val contentType = response.headers[HttpHeaders.ContentType].orEmpty()
        val isHls = url.contains(".m3u8", ignoreCase = true) || contentType.contains("mpegurl", ignoreCase = true)
        val isHtml = contentType.contains("text/html", ignoreCase = true)
        val preview = if (isHls) {
            response
                .bodyAsText()
                .lineSequence()
                .take(3)
                .joinToString(" | ")
                .take(120)
        } else {
            "content-type=$contentType"
        }
        val ok = code in 200..299 && !isHtml && (!isHls || preview.contains("#EXTM3U"))
        return (if (ok) "PASS" else "FAIL") to "HTTP $code $preview"
    }

    private fun seedEnvSettings(repo: FakeProviderSettingsRepository) {
        fun seed(
            provider: String,
            key: String,
            envName: String
        ) {
            val v = System.getenv(envName)?.trim()
            if (!v.isNullOrEmpty()) repo.setSetting(ProviderId(provider), key, v)
        }
        seed("kodik", "api_token", "KODIK_TOKEN")
        seed("yummyanime", "public_token", "YUMMY_PUBLIC_TOKEN")
        seed("yummyanime", "private_token", "YUMMY_PRIVATE_TOKEN")
        seed("animeskip", "client_id", "ANIME_SKIP_CLIENT_ID")
        seed("opensubtitles", "api_key", "OPENSUBTITLES_API_KEY")
        seed("theintrodb", "api_key", "THEINTRODB_API_KEY")
    }
}
