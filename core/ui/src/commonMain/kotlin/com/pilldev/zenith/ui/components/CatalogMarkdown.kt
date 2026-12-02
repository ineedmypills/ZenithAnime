package com.pilldev.zenith.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

public sealed interface CatalogTag {
    public data class Anime(
        val id: Int
    ) : CatalogTag

    public data class Character(
        val id: Int
    ) : CatalogTag

    public data class Person(
        val id: Int
    ) : CatalogTag

    public data class Manga(
        val id: Int
    ) : CatalogTag

    public data class Ranobe(
        val id: Int
    ) : CatalogTag

    public data class ExternalUrl(
        val url: String
    ) : CatalogTag
}

public sealed interface CatalogBlock {
    public data class Text(
        val content: String
    ) : CatalogBlock

    public data class Quote(
        val author: String?,
        val content: String
    ) : CatalogBlock

    public data class Spoiler(
        val title: String?,
        val content: String
    ) : CatalogBlock
}

public fun parseCatalogBlocks(rawInput: String): List<CatalogBlock> {
    if (rawInput.isBlank()) return emptyList()

    // Normalize HTML breaks into newlines for generic markdown
    val input = rawInput
        .replace("<br>", "\n")
        .replace("<br/>", "\n")
        .replace("<br />", "\n")

    val blockRegex = Regex(
        "(?s)\\[quote(?:=([^\\]]+))?\\](.*?)\\[/quote\\]|\\[spoiler(?:=([^\\]]+))?\\](.*?)\\[/spoiler\\]|\\|\\|(.*?)\\|\\||~!(.*?)!~",
    )

    val blocks = mutableListOf<CatalogBlock>()
    var currentIndex = 0

    blockRegex.findAll(input).forEach { match ->
        if (match.range.first > currentIndex) {
            val textPart = input.substring(currentIndex, match.range.first).trim()
            if (textPart.isNotEmpty()) {
                blocks.add(CatalogBlock.Text(textPart))
            }
        }

        if (match.groupValues[2].isNotEmpty()) {
            val author = match.groupValues[1].takeIf { it.isNotEmpty() }
            val content = match.groupValues[2].trim()
            blocks.add(CatalogBlock.Quote(author, content))
        } else if (match.groupValues[4].isNotEmpty()) {
            val title = match.groupValues[3].takeIf { it.isNotEmpty() }
            val content = match.groupValues[4].trim()
            blocks.add(CatalogBlock.Spoiler(title, content))
        } else if (match.groupValues[5].isNotEmpty()) {
            val content = match.groupValues[5].trim()
            blocks.add(CatalogBlock.Spoiler(title = null, content = content))
        } else if (match.groupValues[6].isNotEmpty()) {
            val content = match.groupValues[6].trim()
            blocks.add(CatalogBlock.Spoiler(title = null, content = content))
        }

        currentIndex = match.range.last + 1
    }

    if (currentIndex < input.length) {
        val trailing = input.substring(currentIndex).trim()
        if (trailing.isNotEmpty()) {
            blocks.add(CatalogBlock.Text(trailing))
        }
    }

    return if (blocks.isEmpty()) listOf(CatalogBlock.Text(input)) else blocks
}

public fun buildCatalogAnnotatedString(
    text: String,
    primaryColor: Color,
    onTagAction: (CatalogTag) -> Unit,
): AnnotatedString =
    buildAnnotatedString {
        var currentIndex = 0
        val regex = Regex(
            "\\[(anime|character|person|manga|ranobe|user|club|topic|comment)=(\\d+)\\](.*?)\\[/\\1\\]|" +
                "\\[(anime|character|person|manga|ranobe|user|club|topic|comment)=(\\d+)\\]|" +
                "\\[url=([^\\]]+)\\](.*?)\\[/url\\]|" +
                "\\[url\\](.*?)\\[/url\\]|" +
                "\\[([bius])\\](.*?)\\[/\\9\\]|" +
                "\\[size=(\\d+)\\](.*?)\\[/size\\]|" +
                "<([bi])>(.*?)</\\13>|" +
                "\\[([^\\]]+)\\]\\(([^\\)]+)\\)",
        )

        regex.findAll(text).forEach { matchResult ->
            append(text.substring(currentIndex, matchResult.range.first))

            val groups = matchResult.groupValues

            when {
                groups[1].isNotEmpty() -> {
                    val tag = groups[1]
                    val id = groups[2].toIntOrNull() ?: 0
                    val content = groups[3].ifEmpty { "[${fallbackLabel(tag, id)}]" }
                    appendEntityLink(tag, id, content, primaryColor, onTagAction)
                }
                groups[4].isNotEmpty() -> {
                    val tag = groups[4]
                    val id = groups[5].toIntOrNull() ?: 0
                    val content = "[${fallbackLabel(tag, id)}]"
                    appendEntityLink(tag, id, content, primaryColor, onTagAction)
                }
                groups[6].isNotEmpty() -> {
                    val url = groups[6]
                    val content = groups[7].ifEmpty { url }
                    val link = LinkAnnotation.Clickable(
                        tag = "url",
                        styles = TextLinkStyles(
                            style = SpanStyle(color = primaryColor, textDecoration = TextDecoration.Underline),
                        ),
                        linkInteractionListener = { onTagAction(CatalogTag.ExternalUrl(url)) },
                    )
                    withLink(link) { append(content) }
                }
                groups[8].isNotEmpty() -> {
                    val url = groups[8]
                    val link = LinkAnnotation.Clickable(
                        tag = "url",
                        styles = TextLinkStyles(
                            style = SpanStyle(color = primaryColor, textDecoration = TextDecoration.Underline),
                        ),
                        linkInteractionListener = { onTagAction(CatalogTag.ExternalUrl(url)) },
                    )
                    withLink(link) { append(url) }
                }
                groups[9].isNotEmpty() -> {
                    val styleTag = groups[9]
                    val content = groups[10]
                    val spanStyle = when (styleTag) {
                        "b" -> SpanStyle(fontWeight = FontWeight.Bold)
                        "i" -> SpanStyle(fontStyle = FontStyle.Italic)
                        "u" -> SpanStyle(textDecoration = TextDecoration.Underline)
                        "s" -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                        else -> SpanStyle()
                    }
                    withStyle(spanStyle) { append(content) }
                }
                groups[11].isNotEmpty() -> {
                    val content = groups[12]
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(content) }
                }
                groups[13].isNotEmpty() -> {
                    val tag = groups[13]
                    val content = groups[14]
                    val spanStyle = if (tag == "b") SpanStyle(fontWeight = FontWeight.Bold) else SpanStyle(fontStyle = FontStyle.Italic)
                    withStyle(spanStyle) { append(content) }
                }
                groups[15].isNotEmpty() -> {
                    val content = groups[15]
                    val url = groups[16]
                    val link = LinkAnnotation.Clickable(
                        tag = "url",
                        styles = TextLinkStyles(
                            style = SpanStyle(color = primaryColor, textDecoration = TextDecoration.Underline),
                        ),
                        linkInteractionListener = { onTagAction(CatalogTag.ExternalUrl(url)) },
                    )
                    withLink(link) { append(content) }
                }
            }

            currentIndex = matchResult.range.last + 1
        }

        if (currentIndex < text.length) {
            append(text.substring(currentIndex))
        }
    }

private fun AnnotatedString.Builder.appendEntityLink(
    tag: String,
    id: Int,
    content: String,
    primaryColor: Color,
    onTagAction: (CatalogTag) -> Unit,
) {
    val link = LinkAnnotation.Clickable(
        tag = tag,
        styles = TextLinkStyles(
            style = SpanStyle(color = primaryColor, fontWeight = FontWeight.Bold),
            pressedStyle = SpanStyle(
                color = primaryColor,
                fontWeight = FontWeight.Bold,
                background = primaryColor.copy(alpha = 0.2f),
            ),
        ),
        linkInteractionListener = {
            when (tag) {
                "anime" -> onTagAction(CatalogTag.Anime(id))
                "character" -> onTagAction(CatalogTag.Character(id))
                "person" -> onTagAction(CatalogTag.Person(id))
                "manga" -> onTagAction(CatalogTag.Manga(id))
                "ranobe" -> onTagAction(CatalogTag.Ranobe(id))
                else -> Unit
            }
        },
    )
    withLink(link) {
        append(content)
    }
}

private fun fallbackLabel(
    tag: String,
    id: Int
): String =
    when (tag) {
        "anime" -> "Anime #$id"
        "character" -> "Character #$id"
        "person" -> "Person #$id"
        "manga" -> "Manga #$id"
        "ranobe" -> "Light Novel #$id"
        else -> "#$id"
    }
