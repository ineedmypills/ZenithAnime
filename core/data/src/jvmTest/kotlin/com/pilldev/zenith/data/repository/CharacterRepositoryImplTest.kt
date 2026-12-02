package com.pilldev.zenith.data.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.repository.AppDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterRepositoryImplTest {
    private val testDispatchers =
        object : AppDispatchers {
            override val main = Dispatchers.Unconfined
            override val io = Dispatchers.Unconfined
            override val default = Dispatchers.Unconfined
            override val unconfined = Dispatchers.Unconfined
        }

    @Test
    fun `getCharacter fetches from catalog io and returns parsed domain model`() =
        runTest {
            var requestedUrl: String? = null
            val client =
                HttpClient(
                    MockEngine { request ->
                        requestedUrl = request.url.toString()
                        respond(
                            content = """{"id":38005,"name":"Kyouko Hori","russian":"Кёко Хори"}""",
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    },
                ) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val repo = CharacterRepositoryImpl(client, testDispatchers, baseUrl = "https://example.com")

            val result = repo.getCharacter(38005)

            assertEquals("https://example.com/api/characters/38005", requestedUrl)
            assertTrue(result is Either.Right)
            val character = (result as Either.Right).value
            assertEquals("Kyouko Hori", character.name)
            assertEquals("Кёко Хори", character.russian)
        }

    @Test
    fun `getCharacter returns DomainError Network when server fails`() =
        runTest {
            val client =
                HttpClient(
                    MockEngine {
                        respond(
                            content = "Internal Server Error",
                            status = HttpStatusCode.InternalServerError,
                        )
                    },
                )
            val repo = CharacterRepositoryImpl(client, testDispatchers, baseUrl = "https://example.com")

            val result = repo.getCharacter(38005)

            assertTrue(result is Either.Left)
            assertTrue((result as Either.Left).value is DomainError.Network)
        }
}
