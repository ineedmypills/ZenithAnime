package com.pilldev.zenith.data.quickjs

import co.touchlab.kermit.Logger
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.QuickJsException
import com.dokar.quickjs.QuickJsInterruptedException
import com.dokar.quickjs.binding.asyncFunction
import com.dokar.quickjs.binding.function
import com.pilldev.zenith.data.loader.DefaultProviderWorkerBroker
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.provider.ImportInstructionStep
import com.pilldev.zenith.provider.ZenithProvider
import com.pilldev.zenith.provider.ipc.PROVIDER_WORKER_MAX_HTTP_BODY_BYTES
import com.pilldev.zenith.provider.ipc.ProviderBrokerOperation
import com.pilldev.zenith.provider.ipc.ProviderBrokerResult
import com.pilldev.zenith.provider.ipc.ProviderWorkerAdapter
import com.pilldev.zenith.provider.ipc.ProviderWorkerBlob
import com.pilldev.zenith.provider.ipc.ProviderWorkerClient
import com.pilldev.zenith.provider.ipc.ProviderWorkerFailureCode
import com.pilldev.zenith.provider.ipc.ProviderWorkerMessage
import com.pilldev.zenith.provider.ipc.ProviderWorkerOperation
import com.pilldev.zenith.provider.ipc.ProviderWorkerResult
import com.pilldev.zenith.provider.model.PluginManifest
import com.pilldev.zenith.provider.model.ProviderCapability
import com.pilldev.zenith.provider.model.localizedString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString.Companion.toByteString
import kotlin.random.Random
import kotlin.time.Clock

public class QuickJsProviderClient(
    private val manifest: PluginManifest,
    private val jsCode: String,
    private val pool: QuickJsRuntimePool,
    private val broker: DefaultProviderWorkerBroker,
    private val defaultLocale: String = "en",
) : ProviderWorkerClient {
    private val logger = Logger.withTag("QuickJsProvider[${manifest.id.value}]")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val polymorphicKindJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        classDiscriminator = "kind"
    }

    private val storageMutex = Mutex()
    private val kvStorage = mutableMapOf<String, String>()
    private val cacheStorage = mutableMapOf<String, Pair<String, Long>>()

    override var ready: ProviderWorkerMessage.Ready = ProviderWorkerMessage.Ready(
        manifest = manifest,
        importExtensions = extractInitialExtensions(jsCode, ProviderCapability.IMPORT in manifest.capabilities),
        importInstructions = emptyList(),
        streamExtractorNames = if (ProviderCapability.STREAM_EXTRACTOR in manifest.capabilities) {
            listOf(manifest.id.value)
        } else {
            emptyList()
        },
    )
        private set

    override suspend fun invoke(operation: ProviderWorkerOperation): ProviderWorkerResult {
        val key = manifest.id.value
        return try {
            pool.withRuntime(key) { lease ->
                ensureInitialized(lease)
                dispatchOperation(lease, operation)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuickJsInterruptedException) {
            logger.w(e) { "Provider execution interrupted / timed out" }
            ProviderWorkerResult.Failed(
                code = ProviderWorkerFailureCode.PROVIDER_FAILURE,
                message = "Provider execution timed out: ${e.message}",
            )
        } catch (e: QuickJsException) {
            if (e.message?.contains("out of memory", ignoreCase = true) == true) {
                logger.e(e) { "Provider exceeded QuickJS memory limit, evicting runtime" }
                runCatching { pool.evict(key) }.let { }
                ProviderWorkerResult.Failed(
                    code = ProviderWorkerFailureCode.RESOURCE_LIMIT,
                    message = "Provider exceeded memory ceiling: ${e.message}",
                )
            } else {
                logger.e(e) { "QuickJS evaluation error" }
                ProviderWorkerResult.Failed(
                    code = ProviderWorkerFailureCode.PROVIDER_FAILURE,
                    message = "Provider execution error: ${e.message}",
                )
            }
        } catch (e: Throwable) {
            logger.e(e) { "Unexpected provider failure" }
            ProviderWorkerResult.Failed(
                code = ProviderWorkerFailureCode.PROVIDER_FAILURE,
                message = "Unexpected provider failure: ${e.message}",
            )
        }
    }

    override suspend fun importBackup(data: ByteArray): ProviderWorkerResult {
        if (data.size > MAX_IMPORT_BACKUP_BYTES) {
            return ProviderWorkerResult.Failed(
                code = ProviderWorkerFailureCode.RESOURCE_LIMIT,
                message = "Import backup exceeds ${MAX_IMPORT_BACKUP_BYTES}-byte limit",
            )
        }
        val content = data.decodeToString()
        val opJson = buildJsonObject {
            put("type", JsonPrimitive("ImportBackup"))
            put("providerId", JsonPrimitive(manifest.id.value))
            put("content", JsonPrimitive(content))
            put(
                "input",
                buildJsonObject {
                    put("transferId", JsonPrimitive("import-${data.size}"))
                    put("sizeBytes", JsonPrimitive(data.size.toLong()))
                    put("sha256", JsonPrimitive(data.toByteString().sha256().hex()))
                },
            )
        }.toString()
        val key = manifest.id.value
        return try {
            pool.withRuntime(key) { lease ->
                ensureInitialized(lease)
                dispatchRawOperation(lease, opJson)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuickJsInterruptedException) {
            logger.w(e) { "Provider importBackup interrupted / timed out" }
            ProviderWorkerResult.Failed(
                code = ProviderWorkerFailureCode.PROVIDER_FAILURE,
                message = "Provider execution timed out: ${e.message}",
            )
        } catch (e: Throwable) {
            logger.e(e) { "Unexpected provider importBackup failure" }
            ProviderWorkerResult.Failed(
                code = ProviderWorkerFailureCode.PROVIDER_FAILURE,
                message = "Unexpected provider failure: ${e.message}",
            )
        }
    }

    override suspend fun dispose() {
        try {
            pool.evict(manifest.id.value)
        } catch (e: Throwable) {
            logger.w(e) { "Failed to evict QuickJS runtime for ${manifest.id.value}" }
        }
        try {
            broker.close()
        } catch (e: Throwable) {
            logger.w(e) { "Failed to close broker for ${manifest.id.value}" }
        }
    }

    private suspend fun ensureInitialized(lease: QuickJsRuntimeLease) {
        lease.runConfined { qjs ->
            val isInitialized: Boolean = try {
                qjs.evaluate<Boolean>("typeof globalThis.__zenith_dispatch === 'function'")
            } catch (_: Throwable) {
                false
            }
            if (!isInitialized) {
                setupHostBindings(qjs)
                qjs.evaluate<Any?>("globalThis.__zenith_provider_id = ${json.encodeToString(manifest.id.value)};")
                qjs.evaluate<Any?>("globalThis.__zenith_host_locale = ${json.encodeToString(defaultLocale)};")
                qjs.evaluate<Any?>(code = jsCode, filename = "${manifest.id.value}.bundle.js")
                queryImporterMetadata(qjs)
            }
        }
    }

    private suspend fun queryImporterMetadata(qjs: QuickJs) {
        if (ProviderCapability.IMPORT !in manifest.capabilities) return
        val script = "(function() { var i = globalThis.__zenith_bookmark_importer; return i ? JSON.stringify({ extensions: i.supportedExtensions || [], instructions: i.instructions || [] }) : null; })()"
        val importerJson = try {
            qjs.evaluate<String?>(script)
        } catch (e: Throwable) {
            logger.w(e) { "Failed to query BookmarkImporter metadata from QuickJS" }
            null
        } ?: return

        try {
            val element = json.parseToJsonElement(importerJson).jsonObject
            val extensions = element["extensions"]?.let { exts ->
                json
                    .decodeFromJsonElement<List<String>>(exts)
                    .map { it.removePrefix(".").trim().lowercase() }
                    .filter { it.isNotBlank() }
                    .distinct()
            } ?: emptyList()
            val instructions = element["instructions"]?.let { instrs ->
                json.decodeFromJsonElement<List<ImportInstructionStep>>(instrs)
            } ?: emptyList()

            ready = ready.copy(
                importExtensions = extensions.ifEmpty { ready.importExtensions },
                importInstructions = instructions.ifEmpty { ready.importInstructions },
            )
        } catch (e: Throwable) {
            logger.w(e) { "Failed to decode BookmarkImporter metadata: $importerJson" }
        }
    }

    private fun jsonError(
        msg: String,
        code: Int = 500,
        headers: Map<String, String> = emptyMap()
    ) = buildJsonObject {
        put("statusCode", JsonPrimitive(code))
        put("headers", buildJsonObject { headers.forEach { (k, v) -> put(k, JsonPrimitive(v)) } })
        put("body", JsonPrimitive(msg))
    }.toString()

    private fun setupHostBindings(qjs: QuickJs) {
        qjs.function("__zenith_host_log") { args ->
            val level = args.getOrNull(0)?.toString().orEmpty()
            val message = args.getOrNull(1)?.toString().orEmpty()
            when (level.lowercase()) {
                "debug" -> logger.d { message }
                "warn", "warning" -> logger.w { message }
                "error" -> logger.e { message }
                else -> logger.i { message }
            }
        }

        qjs.asyncFunction("__zenith_host_fetch") { args ->
            val requestJson = args.firstOrNull() as? String
                ?: error("Missing requestJson in __zenith_host_fetch")
            val req = json.parseToJsonElement(requestJson).jsonObject
            val url = req["url"]?.jsonPrimitive?.content.orEmpty()
            val method = req["method"]?.jsonPrimitive?.content ?: "GET"
            val headersMap = req["headers"]?.jsonObject?.mapValues { (_, v) ->
                listOf(v.jsonPrimitive.content)
            } ?: emptyMap()
            val bodyElement = req["body"]
            val isBodyless = method.equals("GET", ignoreCase = true) || method.equals("HEAD", ignoreCase = true)
            val bodyStr = if (!isBodyless && bodyElement != null && bodyElement !is JsonNull) {
                bodyElement.jsonPrimitive.contentOrNull
            } else {
                null
            }
            val bodyBytes = bodyStr?.encodeToByteArray()

            if (bodyBytes != null && bodyBytes.size > PROVIDER_WORKER_MAX_HTTP_BODY_BYTES) {
                return@asyncFunction jsonError("Request body exceeds limit", 413)
            }

            val blob = bodyBytes?.let { ProviderWorkerBlob("req", it.size.toLong(), it.toByteString().sha256().hex()) }
            val httpOp = ProviderBrokerOperation.HttpRequest(url, method, headersMap, blob)
            val brokerResponse = broker.handle(httpOp, bodyBytes)
            when (val brokerResult = brokerResponse.result) {
                is ProviderBrokerResult.HttpResponse -> {
                    val headersObj = buildJsonObject {
                        brokerResult.headers.forEach { (k, v) -> put(k, JsonPrimitive(v.joinToString(", "))) }
                    }
                    val responseBodyStr = brokerResponse.responseBody?.decodeToString().orEmpty()
                    buildJsonObject {
                        put("statusCode", JsonPrimitive(brokerResult.statusCode))
                        put("headers", headersObj)
                        put("body", JsonPrimitive(responseBodyStr))
                    }.toString()
                }
                is ProviderBrokerResult.Failed -> {
                    val lastError = broker.lastDomainError.value
                    val statusCode = when (brokerResult.code) {
                        ProviderWorkerFailureCode.RESOURCE_LIMIT -> 429
                        else -> if (lastError is DomainError.ProviderAntiBotChallenge) 403 else 500
                    }
                    val retryAfterSec = (lastError as? DomainError.ProviderRateLimited)?.retryAfterMs?.let { ((it + 999) / 1000).toString() }
                    val errorHeaders = if (retryAfterSec != null) mapOf("retry-after" to retryAfterSec) else emptyMap()
                    jsonError(brokerResult.message, statusCode, errorHeaders)
                }
                else -> jsonError("Unexpected broker result")
            }
        }

        qjs.asyncFunction("__zenith_host_get_setting") { args ->
            val key = args.firstOrNull()?.toString().orEmpty()
            val resp = broker.handle(ProviderBrokerOperation.GetSetting(key), null)
            (resp.result as? ProviderBrokerResult.Setting)?.value
        }

        qjs.asyncFunction("__zenith_host_set_setting") { args ->
            val key = args.firstOrNull()?.toString().orEmpty()
            val value = args.getOrNull(1)?.toString()
            broker.handle(ProviderBrokerOperation.SetSetting(key, value), null)
            Unit
        }

        qjs.asyncFunction("__zenith_host_get_mirror") {
            val resp = broker.handle(ProviderBrokerOperation.GetEffectiveMirror, null)
            (resp.result as? ProviderBrokerResult.Mirror)?.url.orEmpty()
        }

        qjs.asyncFunction("__zenith_host_resolve_stream") { args ->
            val url = args.getOrNull(1)?.toString() ?: args.getOrNull(0)?.toString().orEmpty()
            val resp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                broker.handle(ProviderBrokerOperation.ResolveStream(url = url, referer = null), null)
            }
            val streams = (resp.result as? ProviderBrokerResult.Streams)?.values.orEmpty()
            json.encodeToString(streams)
        }

        qjs.function("__zenith_host_locale") { defaultLocale }

        qjs.function("__zenith_host_t") { args ->
            val key = args.firstOrNull()?.toString().orEmpty()
            val fallback = args.getOrNull(1)?.toString()
            val locale = args.getOrNull(2)?.toString().takeUnless { it.isNullOrBlank() } ?: defaultLocale
            manifest.localizedString(key, locale = locale, fallback = fallback)
        }

        qjs.asyncFunction("__zenith_host_storage_get") { args ->
            storageMutex.withLock { kvStorage[args.firstOrNull()?.toString().orEmpty()] }
        }
        qjs.asyncFunction("__zenith_host_storage_set") { args ->
            storageMutex.withLock { kvStorage[args.firstOrNull()?.toString().orEmpty()] = args.getOrNull(1)?.toString().orEmpty() }
        }
        qjs.asyncFunction("__zenith_host_storage_del") { args ->
            storageMutex.withLock { kvStorage.remove(args.firstOrNull()?.toString().orEmpty()) }
        }
        qjs.asyncFunction("__zenith_host_storage_clear") { storageMutex.withLock { kvStorage.clear() } }

        qjs.asyncFunction("__zenith_host_cache_get") { args ->
            val now = Clock.System.now().toEpochMilliseconds()
            val key = args.firstOrNull()?.toString().orEmpty()
            storageMutex.withLock {
                val entry = cacheStorage[key]
                if (entry != null && entry.second > now) {
                    entry.first
                } else {
                    cacheStorage.remove(key)
                    null
                }
            }
        }
        qjs.asyncFunction("__zenith_host_cache_set") { args ->
            val ttlMs = args.getOrNull(2)?.toString()?.toLongOrNull() ?: 300_000L
            val expire = Clock.System.now().toEpochMilliseconds() + ttlMs
            storageMutex.withLock { cacheStorage[args.firstOrNull()?.toString().orEmpty()] = args.getOrNull(1)?.toString().orEmpty() to expire }
        }
        qjs.asyncFunction("__zenith_host_cache_del") { args ->
            storageMutex.withLock { cacheStorage.remove(args.firstOrNull()?.toString().orEmpty()) }
        }
        qjs.asyncFunction("__zenith_host_cache_clear") { storageMutex.withLock { cacheStorage.clear() } }
    }

    private suspend fun dispatchOperation(
        lease: QuickJsRuntimeLease,
        operation: ProviderWorkerOperation,
    ): ProviderWorkerResult {
        val opJson = json.encodeToString(ProviderWorkerOperation.serializer(), operation)
        return dispatchRawOperation(lease, opJson)
    }

    private suspend fun dispatchRawOperation(
        lease: QuickJsRuntimeLease,
        opJson: String,
    ): ProviderWorkerResult {
        val deferred = CompletableDeferred<String>()
        val callbackId = "${Clock.System.now().toEpochMilliseconds()}_${Random.nextInt(100000, 999999)}"
        val onResultName = "__zenith_res_$callbackId"
        val onErrorName = "__zenith_err_$callbackId"

        lease.runConfined { qjs ->
            qjs.function(onResultName) { args -> deferred.complete(args.firstOrNull()?.toString().orEmpty()) }
            qjs.function(onErrorName) { args ->
                deferred.completeExceptionally(RuntimeException(args.firstOrNull()?.toString() ?: "Unknown error"))
            }

            val dispatchScript =
                """
                __zenith_dispatch(${Json.encodeToString(kotlinx.serialization.serializer(), opJson)})
                    .then(function(r) { $onResultName(r); })
                    .catch(function(e) { $onErrorName(String(e)); });
                """.trimIndent()
            qjs.evaluate<Any?>(dispatchScript)
        }

        val resultRaw = try {
            deferred.await()
        } finally {
            lease.runConfined { qjs ->
                runCatching {
                    qjs.evaluate<Any?>("delete globalThis.$onResultName; delete globalThis.$onErrorName;")
                }.let { }
            }
        }

        return polymorphicKindJson.decodeFromString(ProviderWorkerResult.serializer(), resultRaw)
    }

    public companion object {
        private const val MAX_IMPORT_BACKUP_BYTES: Int = 16 * 1024 * 1024

        private fun extractInitialExtensions(
            code: String,
            hasImport: Boolean
        ): List<String> {
            if (!hasImport) return emptyList()
            val match = Regex("""supportedExtensions\s*:\s*\[([^\]]*)\]""").find(code) ?: return emptyList()
            val arrayContent = match.groupValues.getOrNull(1) ?: return emptyList()
            return Regex("""["']([^"']+)["']""")
                .findAll(arrayContent)
                .map {
                    it.groupValues[1]
                        .removePrefix(".")
                        .trim()
                        .lowercase()
                }.filter { it.isNotBlank() }
                .distinct()
                .toList()
        }

        public fun create(
            manifest: PluginManifest,
            jsCode: String,
            pool: QuickJsRuntimePool,
            broker: DefaultProviderWorkerBroker,
            defaultLocale: String = "en",
        ): ZenithProvider {
            val client = QuickJsProviderClient(manifest, jsCode, pool, broker, defaultLocale)
            return ProviderWorkerAdapter(client, manifest)
        }
    }
}
