package com.pilldev.zenith.data.repository

import co.touchlab.kermit.Logger
import com.pilldev.zenith.data.local.dao.ZenithSettingsDao
import com.pilldev.zenith.di.AppScope
import com.pilldev.zenith.domain.model.MirrorEvaluation
import com.pilldev.zenith.domain.repository.AppDispatchers
import com.pilldev.zenith.domain.repository.MirrorRepository
import com.pilldev.zenith.domain.repository.ProviderRegistry
import com.pilldev.zenith.provider.model.ProviderId
import com.pilldev.zenith.provider.model.ProviderMirrorSpec
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.util.collections.ConcurrentMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import me.tatarka.inject.annotations.Inject
import kotlin.time.TimeSource

private data class CachedMirrorProbe(
    val evaluations: List<MirrorEvaluation>,
    val timestampMs: Long,
)

@AppScope
@Inject
public open class MirrorRepositoryImpl(
    private val httpClient: HttpClient,
    private val settingsDao: ZenithSettingsDao,
    private val appDispatchers: AppDispatchers,
    private val applicationScope: CoroutineScope,
    private val providerRegistry: ProviderRegistry? = null,
) : MirrorRepository {
    private val logger = Logger.withTag("MirrorRepository")

    private val autoMirrorFlows = ConcurrentMap<String, MutableStateFlow<Boolean>>()
    private val manualMirrorFlows = ConcurrentMap<String, MutableStateFlow<String?>>()
    private val mirrorEvaluationFlows = ConcurrentMap<String, MutableStateFlow<List<MirrorEvaluation>>>()
    private val probeCache = ConcurrentMap<String, CachedMirrorProbe>()

    private companion object {
        private const val CACHE_TTL_MS = 10 * 60 * 1000L // 10 minutes
        private const val KEY_AUTO_PREFIX = "mirror_auto_"
        private const val KEY_MANUAL_PREFIX = "mirror_manual_"
        private const val PROBE_TIMEOUT_MS = 4000L
        private const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"
    }

    override fun isAutoMirror(providerId: String): StateFlow<Boolean> =
        autoMirrorFlows
            .computeIfAbsent(providerId) {
                val key = "$KEY_AUTO_PREFIX$providerId"
                val initial = settingsDao.getBoolean(key, default = true)
                MutableStateFlow(initial)
            }.asStateFlow()

    override fun setAutoMirror(
        providerId: String,
        auto: Boolean
    ) {
        val key = "$KEY_AUTO_PREFIX$providerId"
        settingsDao.putBoolean(key, auto)
        val flow = autoMirrorFlows.computeIfAbsent(providerId) { MutableStateFlow(auto) }
        flow.value = auto
    }

    override fun getManualMirror(providerId: String): StateFlow<String?> =
        manualMirrorFlows
            .computeIfAbsent(providerId) {
                val key = "$KEY_MANUAL_PREFIX$providerId"
                val stored = settingsDao.getString(key, default = "").takeIf { it.isNotBlank() }
                MutableStateFlow(stored)
            }.asStateFlow()

    override fun setManualMirror(
        providerId: String,
        mirror: String?
    ) {
        val key = "$KEY_MANUAL_PREFIX$providerId"
        if (mirror.isNullOrBlank()) {
            settingsDao.remove(key)
        } else {
            val clean = mirror.trim()
            settingsDao.putString(key, clean)
        }
        val flow = manualMirrorFlows.computeIfAbsent(providerId) { MutableStateFlow(mirror) }
        flow.value = mirror?.trim()
    }

    override fun observeMirrorEvaluations(providerId: String): StateFlow<List<MirrorEvaluation>> =
        mirrorEvaluationFlows
            .computeIfAbsent(providerId) {
                MutableStateFlow(emptyList())
            }.asStateFlow()

    override fun getAvailableMirrors(providerId: String): List<ProviderMirrorSpec> {
        val fromRegistry = providerRegistry?.getProvider(ProviderId(providerId))?.manifest?.mirrors
        if (!fromRegistry.isNullOrEmpty()) {
            return fromRegistry
        }
        return emptyList()
    }

    override suspend fun probeMirrors(
        providerId: String,
        forceRefresh: Boolean
    ): List<MirrorEvaluation> =
        withContext(appDispatchers.io) {
            val now = kotlin.time.Clock.System
                .now()
                .toEpochMilliseconds()
            if (!forceRefresh) {
                val cached = probeCache[providerId]
                if (cached != null && (now - cached.timestampMs) < CACHE_TTL_MS) {
                    return@withContext cached.evaluations
                }
            }

            val mirrors = getAvailableMirrors(providerId)
            if (mirrors.isEmpty()) {
                val empty = emptyList<MirrorEvaluation>()
                mirrorEvaluationFlows.computeIfAbsent(providerId) { MutableStateFlow(empty) }.value = empty
                return@withContext empty
            }

            val evaluations = mirrors
                .map { mirror ->
                    async {
                        evaluateSingleMirror(mirror)
                    }
                }.awaitAll()
                .sortedWith(
                    compareByDescending<MirrorEvaluation> { it.isOnline }
                        .thenBy { it.latencyMs }
                )

            probeCache[providerId] = CachedMirrorProbe(evaluations, now)
            mirrorEvaluationFlows.computeIfAbsent(providerId) { MutableStateFlow(evaluations) }.value = evaluations
            evaluations
        }

    private suspend fun evaluateSingleMirror(mirror: ProviderMirrorSpec): MirrorEvaluation {
        val start = TimeSource.Monotonic.markNow()
        return try {
            val response = httpClient.get(mirror.url) {
                timeout {
                    requestTimeoutMillis = PROBE_TIMEOUT_MS
                    connectTimeoutMillis = PROBE_TIMEOUT_MS
                }
                header("User-Agent", DEFAULT_USER_AGENT)
            }
            val latency = start.elapsedNow().inWholeMilliseconds
            val isOnline = response.status.value in 200..399
            MirrorEvaluation(
                url = mirror.url,
                displayName = mirror.displayName,
                isOnline = isOnline,
                latencyMs = latency,
            )
        } catch (e: Exception) {
            MirrorEvaluation(
                url = mirror.url,
                displayName = mirror.displayName,
                isOnline = false,
                latencyMs = 9999L,
                errorMessage = e.message,
            )
        }
    }

    override suspend fun getEffectiveMirror(providerId: String): String =
        withContext(appDispatchers.io) {
            val auto = isAutoMirror(providerId).value
            val manual = getManualMirror(providerId).value

            if (!auto && !manual.isNullOrBlank()) {
                return@withContext manual
            }

            val evaluations = probeMirrors(providerId, forceRefresh = false)
            val best = evaluations.firstOrNull { it.isOnline }
            if (best != null) {
                return@withContext best.url
            }

            if (!manual.isNullOrBlank()) {
                return@withContext manual
            }
            getAvailableMirrors(providerId).firstOrNull()?.url.orEmpty()
        }
}
