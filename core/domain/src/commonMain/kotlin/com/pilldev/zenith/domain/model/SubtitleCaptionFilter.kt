package com.pilldev.zenith.domain.model

/**
 * Intelligent filter for ASS (Advanced SubStation Alpha) subtitle tracks.
 * Separates dialogue lines from screen signs, song lyrics, title cards, and visual typesetting,
 * generating a clean "Captions Only" (Только надписи) subtitle track.
 *
 * Designed for anime viewing with dubbing + signboards.
 */
public object SubtitleCaptionFilter {
    public fun filterCaptionsOnly(assContent: String): String {
        val lines = assContent.lines()
        val filteredLines = filterCaptionsOnly(lines)
        return filteredLines.joinToString("\n")
    }

    public fun filterCaptionsOnly(lines: List<String>): List<String> {
        val script = parseAssScript(lines)
        val captionLineIndexes = script.captionLineIndexes()
        return lines.filterIndexed { index, line ->
            !script.isDialogueLine(index, line) || index in captionLineIndexes
        }
    }

    private fun parseAssScript(lines: List<String>): AssScript {
        var currentSection = AssSection.OTHER
        var eventFormat: AssFormat? = null
        var styleFormat: AssFormat? = null
        val styles = mutableMapOf<String, AssStyle>()
        val events = mutableListOf<AssEvent>()

        for ((index, line) in lines.withIndex()) {
            val trimmed = line.trim()
            if (trimmed.startsWith('[') && trimmed.endsWith(']')) {
                currentSection = AssSection.fromHeader(trimmed)
                continue
            }

            when (currentSection) {
                AssSection.STYLES -> {
                    when {
                        line.startsWithAssPrefix("Format:") -> {
                            styleFormat = AssFormat.fromLine(line)
                        }
                        line.startsWithAssPrefix("Style:") -> {
                            val format = styleFormat ?: AssFormat.defaultStyleFormat()
                            val style = AssStyle.fromLine(line, format)
                            styles[style.key] = style
                        }
                    }
                }
                AssSection.EVENTS -> {
                    when {
                        line.startsWithAssPrefix("Format:") -> {
                            eventFormat = AssFormat.fromLine(line)
                        }
                        line.startsWithAssPrefix("Dialogue:") -> {
                            val format = eventFormat ?: AssFormat.defaultEventFormat()
                            events += AssEvent.fromLine(index, line, format)
                        }
                    }
                }
                AssSection.OTHER -> Unit
            }
        }

        return AssScript(lines = lines, events = events, styles = styles)
    }
}
