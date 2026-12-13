package com.pilldev.zenith.domain.model

public object DubbingStudioParser {
    private val PAREN_AND_BRACKETS_REGEX = Regex("""[\[(].*?[\])]""")
    private val NOISE_SUFFIX_REGEX = Regex(
        """(?i)\b(озвучка|дубляж|субтитры|многоголосый|двухголосый|закадровый|полный дубляж|vo|sub|dub)\b""",
    )
    private val COLLABORATION_SEPARATOR = Regex(
        """\s+(?:&|and|feat\.?|ft\.?|[xх]|(?<!https?:)\/|\+|и|при уч\.?|при участии|with)\s+|,\s*""",
        RegexOption.IGNORE_CASE,
    )

    private val PRESET_STUDIOS: List<StudioDefinition> = listOf(
        StudioDefinition(
            studio = DubbingStudio(id = "subtitles", name = "Субтитры", shortName = "CC"),
            aliases = listOf("субтитры", "сабы", "subtitles", "subs", "sub"),
        ),
        StudioDefinition(
            studio = DubbingStudio(id = "original", name = "Оригинал", shortName = "RAW"),
            aliases = listOf("оригинал", "original", "raw", "японский", "jap", "japanese"),
        ),
        StudioDefinition(
            studio = DubbingStudio(id = "dubbing", name = "Дубляж", shortName = "DUB"),
            aliases = listOf("дубляж", "полный дубляж", "dubbing", "dub"),
        ),
    )

    public fun parse(translationName: String): List<DubbingStudio> {
        val trimmed = translationName.trim()
        if (trimmed.isBlank()) {
            return listOf(createFallbackStudio("Озвучка"))
        }

        // Strip parenthetical tags, dubbing labels, and episode range brackets.
        val cleanName = trimmed
            .replace(PAREN_AND_BRACKETS_REGEX, " ")
            .replace(NOISE_SUFFIX_REGEX, " ")
            .trim()

        val tokens = if (cleanName.isBlank()) {
            listOf(trimmed)
        } else {
            cleanName
                .split(COLLABORATION_SEPARATOR)
                .map { it.trim() }
                .filter { it.isNotBlank() }
        }

        val result = mutableListOf<DubbingStudio>()
        val seenIds = mutableSetOf<String>()

        for (token in tokens) {
            val studio = matchStudio(token)
            if (seenIds.add(studio.id)) {
                result.add(studio)
            }
        }

        return if (result.isEmpty()) {
            listOf(createFallbackStudio(trimmed))
        } else {
            result
        }
    }

    private fun matchStudio(token: String): DubbingStudio {
        val normalized = token.lowercase().trim()

        // 1. Exact or alias match
        for (def in PRESET_STUDIOS) {
            for (alias in def.aliases) {
                if (isAliasMatch(normalized, alias)) {
                    return def.studio
                }
            }
        }

        // 2. Fallback to custom studio
        return createFallbackStudio(token)
    }

    private fun isAliasMatch(
        normalized: String,
        alias: String
    ): Boolean {
        if (normalized == alias) return true
        if (alias.length >= 4) {
            if (normalized.startsWith("$alias ") || normalized.endsWith(" $alias") || normalized.contains(" $alias ")) {
                return true
            }
        }
        return false
    }

    private fun createFallbackStudio(name: String): DubbingStudio {
        val clean = name.trim().ifBlank { "Озвучка" }
        val id = "custom_" + clean.lowercase().replace(Regex("""[^a-zа-я0-9_]"""), "_")
        val shortName = if (clean == "Озвучка") "VO" else generateMonogram(clean)

        return DubbingStudio(
            id = id,
            name = clean,
            shortName = shortName,
        )
    }

    private fun generateMonogram(name: String): String {
        val words = name
            .split(Regex("""[\s\-_/]+"""))
            .filter { it.isNotBlank() }

        return when {
            words.isEmpty() -> "VO"
            words.size == 1 -> {
                val single = words[0]
                if (single.length >= 2) single.take(2).uppercase() else single.uppercase()
            }
            else -> {
                (words[0].take(1) + words[1].take(1)).uppercase()
            }
        }
    }

    private data class StudioDefinition(
        val studio: DubbingStudio,
        val aliases: List<String>,
    )
}
