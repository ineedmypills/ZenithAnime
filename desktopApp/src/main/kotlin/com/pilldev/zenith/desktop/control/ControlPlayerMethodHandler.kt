package com.pilldev.zenith.desktop.control

import com.pilldev.zenith.feature.player.player.ZenithPlayer
import com.pilldev.zenith.navigation.RootComponent
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

internal class ControlPlayerMethodHandler(
    private val getRootComponent: () -> RootComponent?,
) {
    fun handlePlayerStatus(): JsonObject {
        val active = requireActivePlayerChild()
        return ControlPlayerManager.inspect(active.component.player, active.component)
    }

    suspend fun handleSelectTranslation(params: JsonObject): JsonObject {
        val active = requireActivePlayerChild()
        return ControlPlayerManager.selectTranslation(active.component, params)
    }

    suspend fun handleSetQuality(params: JsonObject): JsonObject {
        val active = requireActivePlayerChild()
        return ControlPlayerManager.setQuality(active.component, params)
    }

    suspend fun handleSetShader(params: JsonObject): JsonObject {
        val active = requireActivePlayerChild()
        return ControlPlayerManager.setShader(active.component, params)
    }

    suspend fun handleSkip(params: JsonObject): JsonObject {
        val active = requireActivePlayerChild()
        return ControlPlayerManager.skip(active.component, params)
    }

    fun handlePlayerCommand(params: JsonObject): JsonObject {
        val command = requireNotNull(params["command"]?.jsonPrimitive?.content) { "Missing 'command'" }
        val args = (params["args"]?.jsonArray ?: JsonArray(emptyList())).map { it.jsonPrimitive.content }
        val active = requireActivePlayerChild()

        val success = dispatchPlayerCommand(active.component.player, command, args)
        return buildJsonObject {
            put("success", JsonPrimitive(success))
            put("command", JsonPrimitive(command))
        }
    }

    private fun requireActivePlayerChild(): RootComponent.Child.Player {
        val root = checkNotNull(getRootComponent()) { "RootComponent is not attached" }
        return checkNotNull(root.childStack.value.active.instance as? RootComponent.Child.Player) {
            "Player screen is not currently active"
        }
    }

    private fun dispatchPlayerCommand(
        player: ZenithPlayer,
        command: String,
        args: List<String>,
    ): Boolean =
        when (args.size) {
            0 -> player.command(command)
            1 -> player.command(command, args[0])
            2 -> player.command(command, args[0], args[1])
            3 -> player.command(command, args[0], args[1], args[2])
            else -> player.command(command, args[0], args[1], args[2], args[3])
        }
}
