package com.pilldev.zenith.domain.model

internal val ASS_TOKEN_REGEX: Regex = Regex("""[\p{L}\p{N}]+""")
internal val ASS_CAMEL_TOKEN_REGEX: Regex = Regex("""\p{Lu}?\p{Ll}+|\p{Lu}+(?!\p{Ll})|\p{N}+""")
internal val ASS_OVERRIDE_BLOCK_REGEX: Regex = Regex("""\{[^}]*}""")
internal val ASS_DRAWING_MODE_REGEX: Regex = Regex("""\\p\d+""", RegexOption.IGNORE_CASE)

internal const val VISUAL_STYLE_RATIO: Double = 0.65
internal const val VISUAL_EVENT_SCORE: Int = 3
internal const val STRONG_VISUAL_EVENT_SCORE: Int = 4

internal val EXPLICIT_CAPTION_MARKERS: Set<String> = setOf(
    "sign", "signs", "song", "songs", "lyric", "lyrics", "op", "ed",
    "caption", "captions", "eptitle", "nextep", "opening", "ending",
    "karaoke", "надпис", "надпись", "надписи", "текст", "титр", "титры",
    "вывеска", "вывески", "песня", "песни", "перевод надписей",
)

internal val TYPESET_STYLE_MARKERS: Set<String> = setOf(
    "typeset", "typesetting", "text", "title", "titles", "card", "cards",
    "overlay", "overlays", "screen", "onscreen", "signboard", "notice",
    "notices", "note", "notes", "message", "messages", "phone", "letter",
    "letters", "news", "location", "place", "places", "episode", "episodes",
    "preview", "credit", "credits", "logo", "logos",
)

internal val DIALOGUE_STYLE_NAMES: Set<String> = setOf(
    "default", "defaultitalics", "defaulttop", "defaultitalicstop",
    "defaultoverlap", "flashback", "flashbackitalics", "flashbacktop",
    "flashbackitalicstop", "narration", "main", "dialogue", "speech",
    "основной", "основнойсверху", "курсив", "курсивсверху", "диалог", "речь",
)

internal data class AssScript(
    val lines: List<String>,
    val events: List<AssEvent>,
    val styles: Map<String, AssStyle>,
) {
    private val eventLineIndexes = events.mapTo(mutableSetOf()) { it.lineIndex }

    fun isDialogueLine(
        index: Int,
        line: String,
    ): Boolean = index in eventLineIndexes && line.startsWithAssPrefix("Dialogue:")

    fun captionLineIndexes(): Set<Int> {
        val styleStats = events
            .groupBy { it.styleKey }
            .mapValues { (_, styleEvents) ->
                AssStyleStats(
                    events = styleEvents,
                )
            }

        val directCaptionIndexes = events
            .filter { event -> isCaptionEvent(event, styleStats[event.styleKey]) }
            .mapTo(mutableSetOf()) { it.lineIndex }

        events.groupBy { it.timeGroupKey }.values.forEach { group ->
            if (group.any { it.lineIndex in directCaptionIndexes }) {
                group
                    .filter { event -> isRelatedVisualEvent(event, styleStats[event.styleKey]) }
                    .forEach { event -> directCaptionIndexes += event.lineIndex }
            }
        }

        return directCaptionIndexes
    }

    private fun isCaptionEvent(
        event: AssEvent,
        stats: AssStyleStats?,
    ): Boolean =
        when {
            event.hasExplicitCaptionMarker() -> true
            event.isDrawingEvent -> true
            event.isStrongVisualCaptionCandidate() -> true
            stats != null && isVisualStyle(stats) -> true
            else -> false
        }

    private fun isRelatedVisualEvent(
        event: AssEvent,
        stats: AssStyleStats?,
    ): Boolean =
        when {
            event.isVisualEvent -> true
            event.isDrawingEvent -> true
            stats != null && stats.visualEventRatio >= VISUAL_STYLE_RATIO -> true
            else -> false
        }

    private fun isVisualStyle(stats: AssStyleStats): Boolean = stats.visualEventRatio >= VISUAL_STYLE_RATIO && stats.events.size <= 200
}

internal data class AssStyleStats(
    val events: List<AssEvent>,
) {
    val visualEventRatio: Double =
        if (events.isEmpty()) 0.0 else events.count { it.isVisualEvent }.toDouble() / events.size
}

internal data class AssStyle(
    val name: String,
) {
    val key: String = name.assKey()

    companion object {
        fun fromLine(
            line: String,
            format: AssFormat,
        ): AssStyle {
            val fields = line.assFields(format.fieldCount)
            return AssStyle(name = format.field(fields, "Name"))
        }
    }
}

internal data class AssEvent(
    val lineIndex: Int,
    val line: String,
    val style: String,
    val actor: String,
    val start: String,
    val end: String,
    val text: String,
) {
    val styleKey: String = style.assKey()
    val timeGroupKey: String = "$start->$end"
    val visualScore: Int = calculateVisualScore(text)
    val isVisualEvent: Boolean = visualScore >= VISUAL_EVENT_SCORE
    val isDrawingEvent: Boolean = ASS_DRAWING_MODE_REGEX.containsMatchIn(text)

    fun hasExplicitCaptionMarker(): Boolean = style.hasExplicitCaptionMarker() || actor.hasExplicitCaptionMarker()

    fun isStrongVisualCaptionCandidate(): Boolean =
        when {
            hasExplicitCaptionMarker() -> true
            style.isKnownDialogueStyleName() && visualScore >= STRONG_VISUAL_EVENT_SCORE -> true
            style.isKnownDialogueStyleName() -> false
            style.hasTypesetStyleMarker() -> true
            else -> visualScore >= STRONG_VISUAL_EVENT_SCORE
        }

    companion object {
        fun fromLine(
            lineIndex: Int,
            line: String,
            format: AssFormat,
        ): AssEvent {
            val fields = line.assFields(format.fieldCount)
            return AssEvent(
                lineIndex = lineIndex,
                line = line,
                style = format.field(fields, "Style"),
                actor = format.field(fields, "Name", "Actor"),
                start = format.field(fields, "Start"),
                end = format.field(fields, "End"),
                text = format.field(fields, "Text", "T"),
            )
        }
    }
}

internal data class AssFormat(
    val fields: List<String>,
) {
    val fieldCount: Int = fields.size

    fun field(
        values: List<String>,
        vararg names: String,
    ): String {
        val index = names
            .asSequence()
            .map { name -> fields.indexOfFirst { it.equals(name, ignoreCase = true) } }
            .firstOrNull { it >= 0 }

        return when {
            index == null || index >= values.size -> ""
            else -> values[index].trim()
        }
    }

    companion object {
        fun fromLine(line: String): AssFormat {
            val fields = line.substringAfter(':').split(',').map { it.trim() }
            return AssFormat(fields)
        }

        fun defaultStyleFormat(): AssFormat =
            AssFormat(
                listOf("Name", "Fontname", "Fontsize", "PrimaryColour", "SecondaryColour", "OutlineColour", "BackColour", "Bold", "Italic", "Underline", "StrikeOut", "ScaleX", "ScaleY", "Spacing", "Angle", "BorderStyle", "Outline", "Shadow", "Alignment", "MarginL", "MarginR", "MarginV", "Encoding"),
            )

        fun defaultEventFormat(): AssFormat =
            AssFormat(
                listOf("Layer", "Start", "End", "Style", "Name", "MarginL", "MarginR", "MarginV", "Effect", "Text"),
            )
    }
}

internal enum class AssSection {
    STYLES,
    EVENTS,
    OTHER,
    ;

    companion object {
        fun fromHeader(header: String): AssSection {
            val sectionName = header.trim().removePrefix("[").removeSuffix("]")
            return when {
                sectionName.equals("V4+ Styles", ignoreCase = true) -> STYLES
                sectionName.equals("Events", ignoreCase = true) -> EVENTS
                else -> OTHER
            }
        }
    }
}

internal fun String.startsWithAssPrefix(prefix: String): Boolean = trimStart().startsWith(prefix, ignoreCase = true)

internal fun String.assFields(fieldCount: Int): List<String> = substringAfter(':', missingDelimiterValue = "").split(',', limit = fieldCount)

internal fun String.assTokens(): Set<String> =
    ASS_TOKEN_REGEX
        .findAll(this)
        .flatMap { token -> ASS_CAMEL_TOKEN_REGEX.findAll(token.value).map { it.value.lowercase() } }
        .toSet()

internal fun String.assCompactKey(): String =
    ASS_TOKEN_REGEX
        .findAll(lowercase())
        .joinToString(separator = "") { it.value }

internal fun String.assKey(): String = trim().lowercase()

internal fun String.hasExplicitCaptionMarker(): Boolean = assTokens().any { token -> token in EXPLICIT_CAPTION_MARKERS || token.startsWith("надпис") }

internal fun String.hasTypesetStyleMarker(): Boolean = assTokens().any { it in TYPESET_STYLE_MARKERS } || assCompactKey() in TYPESET_STYLE_MARKERS

internal fun String.isKnownDialogueStyleName(): Boolean = assCompactKey() in DIALOGUE_STYLE_NAMES

internal fun calculateVisualScore(text: String): Int {
    val overrideText = ASS_OVERRIDE_BLOCK_REGEX.findAll(text).joinToString(separator = "") { it.value }
    return listOf(
        3 to listOf("\\pos", "\\move"),
        3 to listOf("\\p1", "\\p2", "\\p3", "\\p4"),
        2 to listOf("\\clip", "\\iclip"),
        1 to listOf("\\fad", "\\fade"),
        1 to listOf("\\fs", "\\fn"),
        1 to listOf("\\c&", "\\1c", "\\2c", "\\3c", "\\4c"),
        1 to listOf("\\blur", "\\be"),
        1 to listOf("\\frz", "\\frx", "\\fry", "\\fscx", "\\fscy"),
        1 to listOf("\\k", "\\ko", "\\kf"),
    ).sumOf { (score, markers) ->
        if (markers.any { overrideText.contains(it, ignoreCase = true) }) score else 0
    }
}
