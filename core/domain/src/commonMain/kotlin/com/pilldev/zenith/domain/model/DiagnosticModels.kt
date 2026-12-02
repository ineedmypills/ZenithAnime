package com.pilldev.zenith.domain.model

public enum class DiagnosticCategory(
    public val displayName: String,
    public val emoji: String
) {
    METADATA_API("Метаданные и Каталоги", "📁"),
    POSTERS("Обложки", "🖼️"),
    TIMECODES("Пропуск OP/ED", "⏱️"),
    MEDIA_SOURCES("Источники и Балансеры", "📦"),
    PARSER("Парсеры релизов", "🔍"),
    STREAM_RESOLVER("Резолверы видеопотоков", "🎬"),
    SUBTITLES("Субтитры", "💬"),
    TORRENT("Торрент-трекеры", "🧲"),
    PLAYER_ENGINE("Видеоплеер и GPU-пайплайн", "▶️"),
    PROVIDERS("Модульные провайдеры", "🧩"),
    SHADERS("GLSL Шейдеры и Апскейлеры", "🎨"),
}

public enum class DiagnosticGroup(
    public val displayName: String,
    public val emoji: String,
    public val description: String,
    public val categories: Set<DiagnosticCategory>,
) {
    SUPER_RUN(
        displayName = "E2E Супер-прогон",
        emoji = "⚡",
        description = "Полный сквозной прогон всей цепочки: от поиска аниме и балансеров до MPV, шейдеров и воспроизведения",
        categories = DiagnosticCategory.entries.toSet(),
    ),
    ALL(
        displayName = "Все компоненты",
        emoji = "🌟",
        description = "Полный комплексный тест всей системы, плеера и шейдеров",
        categories = DiagnosticCategory.entries.toSet(),
    ),
    PROVIDERS(
        displayName = "Модульные провайдеры",
        emoji = "🧩",
        description = "Самотестирование и проверка всех зарегистрированных провайдеров из SDK",
        categories = setOf(DiagnosticCategory.PROVIDERS),
    ),
    METADATA_AND_APIS(
        displayName = "API и Метаданные",
        emoji = "📁",
        description = "Каталоги метаданных, постеры, таймкоды и субтитры",
        categories = setOf(DiagnosticCategory.METADATA_API, DiagnosticCategory.POSTERS, DiagnosticCategory.TIMECODES, DiagnosticCategory.SUBTITLES),
    ),
    PARSERS_AND_SOURCES(
        displayName = "Парсеры и Каталоги",
        emoji = "🔍",
        description = "Установленные источники каталогов и релизов",
        categories = setOf(DiagnosticCategory.PARSER, DiagnosticCategory.MEDIA_SOURCES),
    ),
    STREAM_RESOLVERS(
        displayName = "Резолверы видеопотоков",
        emoji = "🎬",
        description = "Прямые потоки, HLS манифесты и видео-чанки",
        categories = setOf(DiagnosticCategory.STREAM_RESOLVER),
    ),
    TORRENTS(
        displayName = "Торрент-трекеры",
        emoji = "🧲",
        description = "BitTorrent потоки и трекеры провайдеров",
        categories = setOf(DiagnosticCategory.TORRENT),
    ),
    PLAYER_AND_GPU(
        displayName = "Видеоплеер и GPU",
        emoji = "▶️",
        description = "MPV Engine, Vulkan, Anime4K GLSL, HWDEC декодеры",
        categories = setOf(DiagnosticCategory.PLAYER_ENGINE, DiagnosticCategory.SHADERS),
    ),
    SHADERS(
        displayName = "GLSL Шейдеры",
        emoji = "🎨",
        description = "Целостность GLSL файлов, AST хуки, динамический патчинг и матрица пайплайнов",
        categories = setOf(DiagnosticCategory.SHADERS),
    ),
}

public enum class PlaybackStatus(
    public val emoji: String,
    public val label: String
) {
    PLAYING("🟢", "Воспроизводится"),
    DEGRADED_SLOW("🟡", "Медленно / задержка"),
    FAILED_HTTP_ERROR("🔴", "Ошибка HTTP"),
    FAILED_CIPHER("🔴", "Сбой шифра"),
    FAILED_BLOCKED("⛔", "Заблокировано"),
    FAILED_NOT_FOUND("⚪", "Не найдено"),
}

public data class StreamProbeResult(
    val url: String,
    val format: String, // "HLS (m3u8)" / "MP4 Direct"
    val resolution: String,
    val latencyMs: Long,
    val isPlayable: Boolean,
    val httpStatus: Int? = null,
    val mimeType: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val requestHeaders: Map<String, String> = emptyMap(),
    val errorExplanation: String? = null,
    val chunkStatus: Int? = null,
    val chunkLatencyMs: Long? = null,
)

public data class DiagnosticItemResult(
    val id: String,
    val name: String,
    val category: DiagnosticCategory,
    val translationName: String? = null,
    val episodeNumber: Int? = null,
    val playbackStatus: PlaybackStatus,
    val latencyMs: Long,
    val endpointOrUrl: String,
    val details: String,
    val errorExplanation: String? = null,
    val httpStatus: Int? = null,
    val headers: Map<String, String> = emptyMap(),
    val requestHeaders: Map<String, String> = emptyMap(),
    val resolution: String? = null,
    val format: String? = null,
    val logs: List<String> = emptyList(),
)

public data class DiagnosticSuiteReport(
    val timestamp: Long,
    val platform: String,
    val canonicalTitle: String,
    val canonicalId: Int,
    val totalCount: Int,
    val onlineCount: Int,
    val errorCount: Int,
    val items: List<DiagnosticItemResult>,
    val systemEnvironment: Map<String, String> = emptyMap(),
) {
    public fun toMarkdownTable(): String =
        buildString {
            appendLine("### 🛠️ [DEBUG] Zenith.App Full Media & Engine Diagnostic Report")
            appendLine("- **Timestamp (Epoch):** $timestamp")
            appendLine("- **Платформа:** $platform")
            appendLine("- **Канонический тайтл:** $canonicalTitle (Media ID: `$canonicalId`)")
            appendLine("- **Результат диагностики:** `$onlineCount/$totalCount` успешно (Ошибок: `$errorCount`, Успех: `${if (totalCount > 0) (onlineCount * 100 / totalCount) else 0}%`)")
            if (systemEnvironment.isNotEmpty()) {
                appendLine("- **Системное окружение:** " + systemEnvironment.entries.joinToString(", ") { "${it.key}: ${it.value}" })
            }
            appendLine()

            val grouped = items.groupBy { it.category }
            for ((cat, catItems) in grouped) {
                val catOnline = catItems.count { it.playbackStatus == PlaybackStatus.PLAYING }
                appendLine("#### ${cat.emoji} ${cat.displayName} (`$catOnline/${catItems.size}`)")
                appendLine("| Провайдер | Озвучка / Эпизод | Формат | Статус | HTTP | Пинг | Технические детали / Ошибка |")
                appendLine("|---|---|---|---|---|---|---|")
                for (item in catItems) {
                    val dubbingStr = if (item.translationName != null) {
                        "${item.translationName} (эп. ${item.episodeNumber ?: 1})"
                    } else {
                        "N/A"
                    }
                    val formatStr = item.format ?: "N/A"
                    val httpCode = item.httpStatus?.toString() ?: "N/A"
                    val statusStr = "${item.playbackStatus.emoji} ${item.playbackStatus.name}"
                    val detailsClean = if (!item.errorExplanation.isNullOrBlank()) {
                        "❌ **${item.errorExplanation}**"
                    } else {
                        item.details
                    }
                    appendLine("| **${item.name}** | $dubbingStr | `$formatStr` | $statusStr | `$httpCode` | `${item.latencyMs}ms` | $detailsClean |")
                }
                appendLine()
            }

            val allLogs = items.flatMap { it.logs }.filter { it.isNotBlank() }
            if (allLogs.isNotEmpty()) {
                appendLine("---")
                appendLine("#### 📜 Пошаговый подробный лог зондирования и парсинга:")
                appendLine("```text")
                allLogs.forEach { logLine ->
                    appendLine(logLine)
                }
                appendLine("```")
                appendLine()
            }

            appendLine("---")
            appendLine("#### 🔍 Подробный технический дамп потоков и заголовков:")
            appendLine("```json")
            appendLine("[")
            items.forEachIndexed { index, item ->
                val comma = if (index < items.size - 1) "," else ""
                appendLine("  {")
                appendLine("    \"id\": \"${item.id}\",")
                appendLine("    \"provider\": \"${item.name}\",")
                appendLine("    \"category\": \"${item.category.name}\",")
                appendLine("    \"translation\": ${item.translationName?.let { "\"$it\"" } ?: "null"},")
                appendLine("    \"episode\": ${item.episodeNumber ?: "null"},")
                appendLine("    \"playbackStatus\": \"${item.playbackStatus.name}\",")
                appendLine("    \"latencyMs\": ${item.latencyMs},")
                appendLine("    \"httpStatus\": ${item.httpStatus ?: "null"},")
                appendLine("    \"format\": ${item.format?.let { "\"$it\"" } ?: "null"},")
                appendLine("    \"resolution\": ${item.resolution?.let { "\"$it\"" } ?: "null"},")
                appendLine("    \"url\": \"${item.endpointOrUrl.replace("\"", "\\\"")}\",")
                appendLine("    \"error\": ${item.errorExplanation?.let { "\"$it\"" } ?: "null"},")
                appendLine("    \"responseHeadersCount\": ${item.headers.size}")
                appendLine("  }$comma")
            }
            appendLine("]")
            appendLine("```")
        }
}

public sealed interface DiagnosticSuiteProgress {
    public object Idle : DiagnosticSuiteProgress

    public data class Running(
        val currentItem: String,
        val completed: Int,
        val total: Int,
        val currentResults: List<DiagnosticItemResult>,
    ) : DiagnosticSuiteProgress

    public data class Completed(
        val report: DiagnosticSuiteReport,
    ) : DiagnosticSuiteProgress
}
