package com.izivia.ocpi.toolkit211.modules.tariff.http.emsp

import com.izivia.ocpi.toolkit.transport.TransportClient
import com.izivia.ocpi.toolkit.transport.domain.HttpMethod
import com.izivia.ocpi.toolkit.transport.domain.HttpRequest
import com.izivia.ocpi.toolkit.transport.domain.HttpStatus
import com.izivia.ocpi.toolkit211.common.TestWithSerializerProviders
import com.izivia.ocpi.toolkit211.common.TimeProvider
import com.izivia.ocpi.toolkit211.common.TransportClientBuilder
import com.izivia.ocpi.toolkit211.modules.buildHttpRequest
import com.izivia.ocpi.toolkit211.modules.tariff.TariffCpoClient
import com.izivia.ocpi.toolkit211.modules.tariff.TariffEmspServer
import com.izivia.ocpi.toolkit211.modules.tariff.domain.PriceComponent
import com.izivia.ocpi.toolkit211.modules.tariff.domain.Tariff
import com.izivia.ocpi.toolkit211.modules.tariff.domain.TariffDimensionType
import com.izivia.ocpi.toolkit211.modules.tariff.domain.TariffElement
import com.izivia.ocpi.toolkit211.modules.tariff.domain.TariffPartial
import com.izivia.ocpi.toolkit211.modules.tariff.domain.toPartial
import com.izivia.ocpi.toolkit211.modules.tariff.repositories.TariffEmspRepository
import com.izivia.ocpi.toolkit211.modules.tariff.services.TariffEmspService
import com.izivia.ocpi.toolkit211.modules.tariff.services.TariffEmspValidator
import com.izivia.ocpi.toolkit211.modules.versions.domain.ModuleID
import com.izivia.ocpi.toolkit211.modules.versions.repositories.InMemoryVersionsRepository
import com.izivia.ocpi.toolkit211.samples.common.Http4kTransportServer
import com.izivia.ocpi.toolkit211.serialization.OcpiSerializer
import com.izivia.ocpi.toolkit211.serialization.mapper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.contains
import strikt.assertions.isEqualTo
import strikt.assertions.isNotNull
import strikt.assertions.isNull
import java.math.BigDecimal
import java.time.Instant

class TariffEmspHttpPatchTariffTest : TestWithSerializerProviders {
    private val patchedElements = listOf(
        TariffElement(
            priceComponents = listOf(
                PriceComponent(type = TariffDimensionType.TIME, price = BigDecimal("2.50"), stepSize = 300),
            ),
        ),
    )
    private val patchedTariff = Tariff(
        id = "12",
        currency = "EUR",
        elements = patchedElements,
        lastUpdated = Instant.parse("2015-06-29T22:39:09Z"),
    )

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should give only the fields of the PATCH to the repository`(serializer: OcpiSerializer) {
        mapper = serializer
        val patch = slot<TariffPartial>()
        val repository = mockk<TariffEmspRepository> {
            coEvery { patchTariff("NL", "TNM", "12", capture(patch)) } returns patchedTariff
        }

        // Body of the example of mod_tariffs.md, 2.2.3 PATCH Method
        val response = repository.buildTransport().sendBlocking(
            buildHttpRequest(
                HttpMethod.PATCH,
                "/tariffs/NL/TNM/12",
                """{"elements": [{"price_components": [{"type": "TIME", "price": 2.50, "step_size": 300}]}]}""",
            ),
        )

        expectThat(response.status).isEqualTo(HttpStatus.OK)
        expectThat(patch.captured) {
            get { id }.isNull()
            get { currency }.isNull()
            get { lastUpdated }.isNull()
            get { elements?.single()?.priceComponents?.single()?.type }.isEqualTo(TariffDimensionType.TIME)
            get { elements?.single()?.priceComponents?.single()?.price?.compareTo(BigDecimal("2.5")) }.isEqualTo(0)
            get { elements?.single()?.priceComponents?.single()?.stepSize }.isEqualTo(300)
        }
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should answer 404 to a PATCH of an unknown tariff`(serializer: OcpiSerializer) {
        mapper = serializer
        val repository = mockk<TariffEmspRepository> {
            coEvery { patchTariff(any(), any(), any(), any()) } returns null
        }

        val response = repository.buildTransport().sendBlocking(
            buildHttpRequest(HttpMethod.PATCH, "/tariffs/NL/TNM/12", """{"currency": "EUR"}"""),
        )

        expectThat(response.status).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should reject a PATCH whose id is not the one of the path`(serializer: OcpiSerializer) {
        mapper = serializer
        val repository = mockk<TariffEmspRepository> {
            coEvery { patchTariff(any(), any(), any(), any()) } returns patchedTariff
        }

        val response = repository.buildTransport().sendBlocking(
            buildHttpRequest(HttpMethod.PATCH, "/tariffs/NL/TNM/12", """{"id": "13", "currency": "EUR"}"""),
        )

        expectThat(response.body).isNotNull().contains("\"status_code\":2001")
        coVerify(exactly = 0) { repository.patchTariff(any(), any(), any(), any()) }
    }

    @ParameterizedTest
    @MethodSource("getAvailableOcpiSerializers")
    fun `should send a PATCH from the CPO client to the eMSP server`(serializer: OcpiSerializer) {
        mapper = serializer
        val patch = slot<TariffPartial>()
        val requests = mutableListOf<HttpRequest>()
        val repository = mockk<TariffEmspRepository> {
            coEvery { patchTariff("NL", "TNM", "12", capture(patch)) } returns patchedTariff
        }
        val transport = repository.buildTransport()
        val builder = mockk<TransportClientBuilder>()
        coEvery { builder.buildFor("partner", ModuleID.tariffs) } returns object : TransportClient {
            override suspend fun send(request: HttpRequest) = transport.send(
                buildHttpRequest(request.method, "/tariffs${request.path}", request.body),
            ).also { requests.add(request) }
        }

        val result = runBlocking {
            TariffCpoClient(builder, "partner").patchTariff("NL", "TNM", "12", TariffPartial(currency = "EUR"))
        }

        expectThat(requests.single()) {
            get { method }.isEqualTo(HttpMethod.PATCH)
            get { path }.isEqualTo("/NL/TNM/12")
        }
        expectThat(patch.captured).isEqualTo(TariffPartial(currency = "EUR"))
        expectThat(result?.id).isEqualTo(patchedTariff.toPartial().id)
    }

    private fun TransportClient.sendBlocking(request: HttpRequest) = runBlocking { send(request) }

    private fun TariffEmspRepository.buildTransport(): TransportClient {
        val transportServer = Http4kTransportServer("http://localhost:1234", 1234)
        runBlocking {
            TariffEmspServer(
                service = TariffEmspValidator(TariffEmspService(this@buildTransport)),
                timeProvider = TimeProvider { Instant.parse("2015-06-30T21:59:59Z") },
                versionsRepository = InMemoryVersionsRepository(),
                basePathOverride = "/tariffs",
            ).registerOn(transportServer)
        }
        return transportServer.initRouterAndBuildClient()
    }
}
