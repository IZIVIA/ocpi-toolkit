package com.izivia.ocpi.toolkit211.common

import com.izivia.ocpi.toolkit.transport.domain.HttpException
import com.izivia.ocpi.toolkit.transport.domain.HttpStatus
import com.izivia.ocpi.toolkit211.modules.credentials.repositories.PartnerRepository
import com.izivia.ocpi.toolkit211.modules.versions.VersionsClient
import com.izivia.ocpi.toolkit211.samples.common.Http4kTransportClient
import com.izivia.ocpi.toolkit211.serialization.OcpiSerializer
import com.izivia.ocpi.toolkit211.serialization.mapper
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.http4k.core.Response
import org.http4k.core.Status
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo

/**
 * A partner, or a proxy in front of it, may answer with a code missing from [HttpStatus], like Cloudflare with 520.
 */
class UnknownHttpStatusClientTest : TestWithSerializerProviders {

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `unknown status with an OCPI error body throws an OcpiException`(serializer: OcpiSerializer) {
        mapper = serializer
        val client = versionsClientAnswering(
            code = 520,
            body = """{"status_code":3001,"status_message":"Oops","timestamp":"2026-10-05T10:00:00Z"}""",
        )

        val error = assertThrows<OcpiException> { runBlocking { client.getVersions() } }

        expectThat(error) {
            get { httpStatus }.isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
            get { ocpiStatusCode }.isEqualTo(3001)
            get { message }.isEqualTo("Oops")
        }
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `unknown status with a body that is not OCPI throws an HttpException`(serializer: OcpiSerializer) {
        mapper = serializer
        val client = versionsClientAnswering(code = 520, body = "<html>Web server returned an unknown error</html>")

        val error = assertThrows<HttpException> { runBlocking { client.getVersions() } }

        expectThat(error.status).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
    }

    private fun versionsClientAnswering(code: Int, body: String): VersionsClient {
        val url = "http://partner/versions"
        val transport = Http4kTransportClient { Response(Status(code, "")).body(body) }
        val partnerRepository = mockk<PartnerRepository>()
        coEvery { partnerRepository.getPartnerUrl("partner") } returns url
        val transportClientBuilder = mockk<TransportClientBuilder>()
        coEvery { transportClientBuilder.buildFor("partner", url, true) } returns transport
        return VersionsClient(transportClientBuilder, "partner", partnerRepository)
    }
}
