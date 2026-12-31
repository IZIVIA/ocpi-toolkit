package com.izivia.ocpi.toolkit211.modules.commands.http.emsp

import com.izivia.ocpi.toolkit.transport.TransportClient
import com.izivia.ocpi.toolkit.transport.domain.HttpRequest
import com.izivia.ocpi.toolkit.transport.domain.HttpResponse
import com.izivia.ocpi.toolkit.transport.domain.HttpStatus
import com.izivia.ocpi.toolkit211.common.TestWithSerializerProviders
import com.izivia.ocpi.toolkit211.common.TransportClientBuilder
import com.izivia.ocpi.toolkit211.modules.commands.CommandEmspClient
import com.izivia.ocpi.toolkit211.modules.tokens.domain.Token
import com.izivia.ocpi.toolkit211.modules.tokens.domain.TokenType
import com.izivia.ocpi.toolkit211.modules.tokens.domain.WhitelistType
import com.izivia.ocpi.toolkit211.modules.versions.domain.ModuleID
import com.izivia.ocpi.toolkit211.serialization.OcpiSerializer
import com.izivia.ocpi.toolkit211.serialization.mapper
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.contains
import strikt.assertions.isEqualTo
import strikt.assertions.isNotNull
import java.time.Instant

class CommandEmspClientResponseUrlTest : TestWithSerializerProviders {
    private val responseUrl = "https://emsp.example.com/ocpi/emsp/2.1.1/commands/callback/42"
    private val token = Token(
        uid = "012345678",
        type = TokenType.RFID,
        authId = "FA54320",
        issuer = "TheNewMotion",
        valid = true,
        whitelist = WhitelistType.ALLOWED,
        lastUpdated = Instant.parse("2015-06-29T22:39:09Z"),
    )

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should send response_url in START_SESSION`(serializer: OcpiSerializer) =
        expectResponseUrlSent(serializer, "/START_SESSION") {
            postStartSession(
                responseUrl = responseUrl,
                token = token,
                locationId = "LOC1",
                evseUid = null,
                connectorId = null,
            )
        }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should send response_url in STOP_SESSION`(serializer: OcpiSerializer) =
        expectResponseUrlSent(serializer, "/STOP_SESSION") {
            postStopSession(responseUrl = responseUrl, sessionId = "SESSION1")
        }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should send response_url in RESERVE_NOW`(serializer: OcpiSerializer) =
        expectResponseUrlSent(serializer, "/RESERVE_NOW") {
            postReserveNow(
                responseUrl = responseUrl,
                token = token,
                expiryDate = Instant.parse("2015-06-30T22:39:09Z"),
                reservationId = 42,
                locationId = "LOC1",
                evseUid = null,
            )
        }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should send response_url in UNLOCK_CONNECTOR`(serializer: OcpiSerializer) =
        expectResponseUrlSent(serializer, "/UNLOCK_CONNECTOR") {
            postUnlockConnector(
                responseUrl = responseUrl,
                locationId = "LOC1",
                evseUid = "EVSE1",
                connectorId = "1",
            )
        }

    private fun expectResponseUrlSent(
        serializer: OcpiSerializer,
        path: String,
        command: suspend CommandEmspClient.() -> Unit,
    ) {
        mapper = serializer
        val requests = mutableListOf<HttpRequest>()
        val builder = mockk<TransportClientBuilder>()
        coEvery { builder.buildFor("partner", ModuleID.commands) } returns object : TransportClient {
            override suspend fun send(request: HttpRequest): HttpResponse {
                requests.add(request)
                return HttpResponse(
                    HttpStatus.OK,
                    """{"data":{"result":"ACCEPTED"},"status_code":1000,"timestamp":"2015-06-30T21:59:59Z"}""",
                )
            }
        }

        runBlocking { CommandEmspClient(builder, "partner").command() }

        expectThat(requests.single()) {
            get { this.path }.isEqualTo(path)
            get { body }.isNotNull().contains("\"response_url\":\"$responseUrl\"")
        }
    }
}
