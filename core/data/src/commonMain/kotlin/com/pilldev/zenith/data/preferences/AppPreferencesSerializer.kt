package com.pilldev.zenith.data.preferences

import androidx.datastore.core.okio.OkioSerializer
import co.touchlab.kermit.Logger
import com.pilldev.zenith.domain.model.AppPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

public object AppPreferencesSerializer : OkioSerializer<AppPreferences> {
    private val logger = Logger.withTag("AppPreferencesSerializer")
    override val defaultValue: AppPreferences = AppPreferences()

    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    override suspend fun readFrom(source: BufferedSource): AppPreferences =
        try {
            val string = source.readUtf8()
            if (string.isBlank()) {
                defaultValue
            } else {
                json.decodeFromString(AppPreferences.serializer(), string)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w(e) { "AppPreferencesSerializer: Failed to deserialize preferences JSON, falling back to defaultValue" }
            defaultValue
        }

    override suspend fun writeTo(
        t: AppPreferences,
        sink: BufferedSink
    ) {
        val string = json.encodeToString(AppPreferences.serializer(), t)
        sink.writeUtf8(string)
    }
}
