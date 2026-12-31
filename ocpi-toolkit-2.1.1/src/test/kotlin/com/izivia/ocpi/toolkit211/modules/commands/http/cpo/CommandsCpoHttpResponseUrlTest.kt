package com.izivia.ocpi.toolkit211.modules.commands.http.cpo

import com.izivia.ocpi.toolkit.transport.domain.HttpMethod
import com.izivia.ocpi.toolkit.transport.domain.HttpStatus
import com.izivia.ocpi.toolkit211.common.TestWithSerializerProviders
import com.izivia.ocpi.toolkit211.modules.buildHttpRequest
import com.izivia.ocpi.toolkit211.modules.commands.CommandCpoInterface
import com.izivia.ocpi.toolkit211.modules.commands.domain.CommandResponse
import com.izivia.ocpi.toolkit211.modules.commands.domain.CommandResponseType
import com.izivia.ocpi.toolkit211.modules.commands.domain.ReserveNow
import com.izivia.ocpi.toolkit211.modules.commands.domain.StartSession
import com.izivia.ocpi.toolkit211.modules.commands.domain.StopSession
import com.izivia.ocpi.toolkit211.modules.commands.domain.UnlockConnector
import com.izivia.ocpi.toolkit211.serialization.OcpiSerializer
import com.izivia.ocpi.toolkit211.serialization.mapper
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo

class CommandsCpoHttpResponseUrlTest : TestWithSerializerProviders {
    private val accepted = CommandResponse(result = CommandResponseType.ACCEPTED)
    private val responseUrl = "https://emsp.example.com/ocpi/emsp/2.1.1/commands/callback/42"
    private val token = """
        {
          "uid": "012345678",
          "type": "RFID",
          "auth_id": "FA54320",
          "issuer": "TheNewMotion",
          "valid": true,
          "whitelist": "ALLOWED",
          "last_updated": "2015-06-29T22:39:09Z"
        }
    """.trimIndent()

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should give the response_url of START_SESSION to the service`(serializer: OcpiSerializer) {
        mapper = serializer
        val command = slot<StartSession>()
        val service = mockk<CommandCpoInterface> {
            coEvery { postStartSession(any(), capture(command)) } returns accepted
        }

        service.post(
            "START_SESSION",
            """{"response_url": "$responseUrl", "token": $token, "location_id": "LOC1"}""",
        )

        expectThat(command.captured.responseUrl).isEqualTo(responseUrl)
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should give the response_url of STOP_SESSION to the service`(serializer: OcpiSerializer) {
        mapper = serializer
        val command = slot<StopSession>()
        val service = mockk<CommandCpoInterface> {
            coEvery { postStopSession(any(), capture(command)) } returns accepted
        }

        service.post("STOP_SESSION", """{"response_url": "$responseUrl", "session_id": "SESSION1"}""")

        expectThat(command.captured.responseUrl).isEqualTo(responseUrl)
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should give the response_url of RESERVE_NOW to the service`(serializer: OcpiSerializer) {
        mapper = serializer
        val command = slot<ReserveNow>()
        val service = mockk<CommandCpoInterface> {
            coEvery { postReserveNow(any(), capture(command)) } returns accepted
        }

        service.post(
            "RESERVE_NOW",
            """
                {
                  "response_url": "$responseUrl",
                  "token": $token,
                  "expiry_date": "2015-06-30T22:39:09Z",
                  "reservation_id": 42,
                  "location_id": "LOC1"
                }
            """.trimIndent(),
        )

        expectThat(command.captured.responseUrl).isEqualTo(responseUrl)
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should give the response_url of UNLOCK_CONNECTOR to the service`(serializer: OcpiSerializer) {
        mapper = serializer
        val command = slot<UnlockConnector>()
        val service = mockk<CommandCpoInterface> {
            coEvery { postUnlockConnector(any(), capture(command)) } returns accepted
        }

        service.post(
            "UNLOCK_CONNECTOR",
            """{"response_url": "$responseUrl", "location_id": "LOC1", "evse_uid": "EVSE1", "connector_id": "1"}""",
        )

        expectThat(command.captured.responseUrl).isEqualTo(responseUrl)
    }

    private fun CommandCpoInterface.post(command: String, body: String) {
        val response = buildServer().send(buildHttpRequest(HttpMethod.POST, "/commands/$command", body = body))
        expectThat(response.status).isEqualTo(HttpStatus.OK)
    }
}
