package com.pilldev.zenith.desktop.control

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Request frame model for Zenith Control Protocol.
 */
@Serializable
public data class ControlRequest(
    val id: Long = 0L,
    val method: String,
    val params: JsonObject = JsonObject(emptyMap()),
)

/**
 * Response frame model for Zenith Control Protocol.
 */
@Serializable
public data class ControlResponse(
    val id: Long = 0L,
    val result: JsonElement? = null,
    val error: String? = null,
) {
    public companion object {
        public fun success(
            id: Long,
            data: JsonElement
        ): ControlResponse =
            ControlResponse(
                id = id,
                result = buildJsonObject {
                    put("status", JsonPrimitive("ok"))
                    put("data", data)
                },
                error = null,
            )

        public fun error(
            id: Long,
            message: String
        ): ControlResponse =
            ControlResponse(
                id = id,
                result = null,
                error = message,
            )
    }
}

/**
 * JSON serialization parser/formatter for the control protocol wire.
 */
public object ControlProtocolJson {
    private val JSON: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    public fun parseRequest(rawLine: String): ControlRequest? =
        runCatching {
            JSON.decodeFromString<ControlRequest>(rawLine)
        }.getOrNull()

    public fun parseResponse(rawLine: String): ControlResponse? =
        runCatching {
            JSON.decodeFromString<ControlResponse>(rawLine)
        }.getOrNull()

    public fun parseElement(rawJson: String): kotlinx.serialization.json.JsonElement = JSON.parseToJsonElement(rawJson)

    public fun formatResponse(response: ControlResponse): String = JSON.encodeToString(ControlResponse.serializer(), response)
}
