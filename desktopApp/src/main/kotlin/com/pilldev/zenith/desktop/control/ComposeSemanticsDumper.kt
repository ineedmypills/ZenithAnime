package com.pilldev.zenith.desktop.control

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull

/**
 * Semantics tree extractor and serialization utilities for autonomous AI agents.
 * Inspects Compose SemanticsNode hierarchies into JSON or compact tree representations.
 */
public object ComposeSemanticsDumper {
    public fun dumpTree(
        node: SemanticsNode,
        depth: Int = 0,
    ): String {
        val indent = "  ".repeat(depth)
        val branch = if (depth == 0) "ROOT: " else "├── "
        val info = extractNodeInfo(node)

        val builder = StringBuilder()
        builder
            .append(indent)
            .append(branch)
            .append(info.toSummaryString())
            .append("\n")

        for (child in node.children) {
            builder.append(dumpTree(child, depth + 1))
        }

        return builder.toString()
    }

    public fun dumpJson(
        node: SemanticsNode,
        indentLevel: Int = 0,
    ): String {
        val info = extractNodeInfo(node)
        val baseIndent = "  ".repeat(indentLevel)
        val childIndent = "  ".repeat(indentLevel + 1)
        val builder = StringBuilder()

        builder.append(baseIndent).append("{\n")
        appendPropertiesJson(builder, info, childIndent)
        appendBoundsJson(builder, info, childIndent)

        if (node.children.isNotEmpty()) {
            builder.append(",\n").append(childIndent).append("\"children\": [\n")
            val childJsons = node.children.map { dumpJson(it, indentLevel + 2) }
            builder.append(childJsons.joinToString(",\n"))
            builder.append("\n").append(childIndent).append("]")
        }

        builder.append("\n").append(baseIndent).append("}")
        return builder.toString()
    }

    public fun findNodeByTag(
        node: SemanticsNode,
        tag: String,
    ): SemanticsNode? {
        val currentTag = node.config.getOrNull(SemanticsProperties.TestTag)
        if (currentTag == tag) return node
        for (child in node.children) {
            val found = findNodeByTag(child, tag)
            if (found != null) return found
        }
        return null
    }

    public fun extractNodeInfo(node: SemanticsNode): NodeSemanticsInfo {
        val config: SemanticsConfiguration = node.config

        val testTag: String? = config.getOrNull(SemanticsProperties.TestTag)
        val roleName: String? = config.getOrNull(SemanticsProperties.Role)?.toString()
        val contentDescList = config.getOrNull(SemanticsProperties.ContentDescription)
        val contentDesc = contentDescList?.joinToString(", ")

        val textList = mutableListOf<String>()
        config.getOrNull(SemanticsProperties.Text)?.forEach { textList.add(it.text) }
        config.getOrNull(SemanticsProperties.EditableText)?.let { textList.add(it.text) }

        val isClickable = config.contains(SemanticsActions.OnClick)
        val isDisabled = config.contains(SemanticsProperties.Disabled)
        val isSelected = config.getOrNull(SemanticsProperties.Selected)
        val isFocused = config.getOrNull(SemanticsProperties.Focused)

        return NodeSemanticsInfo(
            id = node.id,
            testTag = testTag,
            role = roleName,
            texts = textList,
            contentDescription = contentDesc,
            enabled = !isDisabled,
            isClickable = isClickable,
            isSelected = isSelected,
            isFocused = isFocused,
            bounds = node.boundsInRoot,
        )
    }

    private fun appendPropertiesJson(
        builder: StringBuilder,
        info: NodeSemanticsInfo,
        childIndent: String,
    ) {
        builder
            .append(childIndent)
            .append("\"id\": ")
            .append(info.id)
            .append(",\n")
        if (info.testTag != null) {
            builder
                .append(childIndent)
                .append("\"testTag\": \"")
                .append(escapeJson(info.testTag))
                .append("\",\n")
        }
        if (info.role != null) {
            builder
                .append(childIndent)
                .append("\"role\": \"")
                .append(escapeJson(info.role))
                .append("\",\n")
        }
        if (info.texts.isNotEmpty()) {
            val escapedTexts = info.texts.joinToString("\", \"") { escapeJson(it) }
            builder
                .append(childIndent)
                .append("\"text\": [\"")
                .append(escapedTexts)
                .append("\"],\n")
        }
        if (info.contentDescription != null) {
            builder
                .append(childIndent)
                .append("\"contentDescription\": \"")
                .append(escapeJson(info.contentDescription))
                .append("\",\n")
        }
        appendStatePropertiesJson(builder, info, childIndent)
    }

    private fun appendStatePropertiesJson(
        builder: StringBuilder,
        info: NodeSemanticsInfo,
        childIndent: String,
    ) {
        builder
            .append(childIndent)
            .append("\"enabled\": ")
            .append(info.enabled)
            .append(",\n")
        builder
            .append(childIndent)
            .append("\"clickable\": ")
            .append(info.isClickable)
            .append(",\n")
        if (info.isSelected != null) {
            builder
                .append(childIndent)
                .append("\"selected\": ")
                .append(info.isSelected)
                .append(",\n")
        }
        if (info.isFocused != null) {
            builder
                .append(childIndent)
                .append("\"focused\": ")
                .append(info.isFocused)
                .append(",\n")
        }
    }

    private fun appendBoundsJson(
        builder: StringBuilder,
        info: NodeSemanticsInfo,
        childIndent: String,
    ) {
        builder
            .append(childIndent)
            .append("\"bounds\": {")
            .append("\"left\": ")
            .append(info.bounds.left.toInt())
            .append(", ")
            .append("\"top\": ")
            .append(info.bounds.top.toInt())
            .append(", ")
            .append("\"right\": ")
            .append(info.bounds.right.toInt())
            .append(", ")
            .append("\"bottom\": ")
            .append(info.bounds.bottom.toInt())
            .append(", ")
            .append("\"width\": ")
            .append(info.bounds.width.toInt())
            .append(", ")
            .append("\"height\": ")
            .append(info.bounds.height.toInt())
            .append("}")
    }

    private fun escapeJson(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\b", "\\b")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
}

public data class NodeSemanticsInfo(
    public val id: Int,
    public val testTag: String?,
    public val role: String?,
    public val texts: List<String>,
    public val contentDescription: String?,
    public val enabled: Boolean,
    public val isClickable: Boolean,
    public val isSelected: Boolean?,
    public val isFocused: Boolean?,
    public val bounds: Rect,
) {
    public fun toSummaryString(): String {
        val parts = mutableListOf<String>()
        parts.add("Node #$id")
        if (testTag != null) parts.add("tag=\"$testTag\"")
        if (role != null) parts.add("role=$role")
        if (texts.isNotEmpty()) parts.add("text=\"${texts.joinToString(", ")}\"")
        if (contentDescription != null) parts.add("desc=\"$contentDescription\"")
        if (!enabled) parts.add("disabled")
        if (isClickable) parts.add("clickable")
        if (isSelected == true) parts.add("selected")
        if (isFocused == true) parts.add("focused")
        parts.add("bounds=[${bounds.left.toInt()},${bounds.top.toInt()},${bounds.right.toInt()},${bounds.bottom.toInt()}]")
        return parts.joinToString(" | ")
    }
}
