package com.pilldev.zenith.desktop.control

import androidx.compose.runtime.tooling.ComposeToolingApi
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.awt.Point

@OptIn(ComposeToolingApi::class)
internal class ControlUiMethodHandler(
    private val getWindow: () -> ComposeWindow?,
) {
    fun handleDumpTree(params: JsonObject): JsonObject {
        val format = params["format"]?.jsonPrimitive?.content ?: "json"
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        val owners = window.semanticsOwners

        if (owners.isEmpty()) {
            return buildJsonObject {
                put("format", JsonPrimitive(format))
                put("content", JsonPrimitive("Tree empty (no semantics owners registered)"))
            }
        }
        return buildJsonObject {
            put("format", JsonPrimitive(format))
            if (format == "compact") {
                val treeText = owners.joinToString("\n---\n") { ComposeSemanticsDumper.dumpTree(it.rootSemanticsNode) }
                put("content", JsonPrimitive(treeText))
            } else {
                val nodesArray =
                    buildJsonArray {
                        for (owner in owners) {
                            val rawJson = ComposeSemanticsDumper.dumpJson(owner.rootSemanticsNode)
                            add(ControlProtocolJson.parseElement(rawJson))
                        }
                    }
                put("nodes", nodesArray)
            }
        }
    }

    suspend fun handleClick(params: JsonObject): JsonObject {
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        val tag = params["tag"]?.jsonPrimitive?.content ?: params["testTag"]?.jsonPrimitive?.content

        if (tag != null) {
            val semanticsHandled = tryClickSemanticsAction(window, tag)
            if (semanticsHandled != null) {
                return buildJsonObject {
                    put("dispatched", JsonPrimitive(true))
                    put("invokedSemanticsOnClick", JsonPrimitive(semanticsHandled))
                    put("tag", JsonPrimitive(tag))
                }
            }
        }

        val point = resolveTargetPoint(window, tag, params)
        ControlInputDispatcher.dispatchClick(window, point.x, point.y)
        return buildJsonObject {
            put("dispatched", JsonPrimitive(true))
            put("x", JsonPrimitive(point.x))
            put("y", JsonPrimitive(point.y))
        }
    }

    private fun tryClickSemanticsAction(
        window: ComposeWindow,
        tag: String
    ): Boolean? {
        val matchedNode = window.semanticsOwners
            .asSequence()
            .mapNotNull { ComposeSemanticsDumper.findNodeByTag(it.rootSemanticsNode, tag) }
            .firstOrNull() ?: return null
        val clickAction = matchedNode.config.getOrNull(SemanticsActions.OnClick) ?: return null
        return clickAction.action?.invoke() ?: false
    }

    private fun resolveTargetPoint(
        window: ComposeWindow,
        tag: String?,
        params: JsonObject
    ): Point {
        if (tag != null) {
            return checkNotNull(resolveTagCoordinates(window, tag)) { "Could not find node with tag: '$tag'" }
        }
        val x = requireNotNull(params["x"]?.jsonPrimitive?.intOrNull) { "Missing 'x' or 'tag'" }
        val y = requireNotNull(params["y"]?.jsonPrimitive?.intOrNull) { "Missing 'y' or 'tag'" }
        return Point(x, y)
    }

    suspend fun handleKeyPress(params: JsonObject): JsonObject {
        val key = requireNotNull(params["key"]?.jsonPrimitive?.content) { "Missing 'key'" }
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }
        ControlInputDispatcher.dispatchKeyPress(window, key)
        return buildJsonObject {
            put("dispatched", JsonPrimitive(true))
            put("pressed", JsonPrimitive(true))
            put("key", JsonPrimitive(key))
        }
    }

    suspend fun handleTypeText(params: JsonObject): JsonObject {
        val text = requireNotNull(params["text"]?.jsonPrimitive?.content) { "Missing 'text'" }
        val tag = params["tag"]?.jsonPrimitive?.content ?: params["testTag"]?.jsonPrimitive?.content
        val window = checkNotNull(getWindow()) { "ComposeWindow is not attached" }

        if (tag != null) {
            val tagPoint = resolveTagCoordinates(window, tag)
            if (tagPoint != null) {
                ControlInputDispatcher.dispatchClick(window, tagPoint.x, tagPoint.y)
                kotlinx.coroutines.delay(50)
            }
        }

        ControlInputDispatcher.dispatchTypeText(window, text)
        return buildJsonObject {
            put("typed", JsonPrimitive(true))
            put("text", JsonPrimitive(text))
        }
    }

    private fun resolveTagCoordinates(
        window: ComposeWindow,
        tag: String,
    ): Point? {
        val node =
            window.semanticsOwners
                .asSequence()
                .mapNotNull { ComposeSemanticsDumper.findNodeByTag(it.rootSemanticsNode, tag) }
                .firstOrNull() ?: return null

        val bounds = node.boundsInWindow
        return Point((bounds.left + bounds.width / 2f).toInt(), (bounds.top + bounds.height / 2f).toInt())
    }
}
