package com.izivia.ocpi.toolkit211.modules.credentials

import com.izivia.ocpi.toolkit.transport.TransportClient
import com.izivia.ocpi.toolkit.transport.domain.HttpResponse
import com.izivia.ocpi.toolkit.transport.domain.HttpStatus
import com.izivia.ocpi.toolkit211.common.OcpiClientInvalidParametersException
import com.izivia.ocpi.toolkit211.common.OcpiClientMethodNotAllowedException
import com.izivia.ocpi.toolkit211.common.TransportClientBuilder
import com.izivia.ocpi.toolkit211.modules.credentials.domain.Credentials
import com.izivia.ocpi.toolkit211.modules.credentials.repositories.PartnerRepository
import com.izivia.ocpi.toolkit211.modules.credentials.services.CredentialsServerService
import com.izivia.ocpi.toolkit211.modules.locations.domain.BusinessDetails
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import strikt.api.expectThrows

/**
 * The url of the Credentials object sent by a partner has to be stored: it is the one used later on to retrieve its
 * versions.
 */
class CredentialsServerServicePartnerUrlTest {

    private val versionsBody =
        """{"data":[{"version":"2.1.1","url":"http://sender/2.1.1"}],"status_code":1000,""" +
            """"timestamp":"2026-01-01T00:00:00Z"}"""
    private val versionDetailsBody =
        """{"data":{"version":"2.1.1","endpoints":[]},"status_code":1000,"timestamp":"2026-01-01T00:00:00Z"}"""

    private val versionsUrl = "http://sender/new/versions"
    private val credentials = Credentials(
        token = "newClientToken",
        url = versionsUrl,
        businessDetails = BusinessDetails(name = "Sender"),
        partyId = "ABC",
        countryCode = "FR",
    )

    private val partnerRepository = mockk<PartnerRepository>(relaxed = true).also {
        coEvery { it.getPartnerIdByCredentialsServerToken(any()) } returns null
        coEvery { it.getPartnerIdByCredentialsTokenA(any()) } returns null
        coEvery { it.saveCredentialsServerToken(any(), any()) } returns "newServerToken"
    }

    private val service = CredentialsServerService(
        partnerRepository = partnerRepository,
        credentialsDetailsRepository = mockk(relaxed = true),
        transportClientBuilder = transportClientBuilder(),
        serverVersionsUrlProvider = { "http://receiver/versions" },
        requiredEndpoints = null,
    )

    @Test
    fun `post with token A saves the partner url`() {
        coEvery { partnerRepository.getPartnerIdByCredentialsTokenA("tokenA") } returns "partner"

        runBlocking { service.post(token = "tokenA", credentials = credentials, debugHeaders = emptyMap()) }

        coVerify(exactly = 1) { partnerRepository.savePartnerUrl("partner", versionsUrl) }
    }

    @Test
    fun `post with the server token of an unregistered client saves the partner url`() {
        coEvery { partnerRepository.getPartnerIdByCredentialsServerToken("serverToken") } returns "partner"
        coEvery { partnerRepository.getCredentialsClientToken("partner") } returns null

        runBlocking { service.post(token = "serverToken", credentials = credentials, debugHeaders = emptyMap()) }

        coVerify(exactly = 1) { partnerRepository.savePartnerUrl("partner", versionsUrl) }
    }

    @Test
    fun `put saves the new partner url`() {
        coEvery { partnerRepository.getPartnerIdByCredentialsServerToken("serverToken") } returns "partner"
        coEvery { partnerRepository.getPartnerUrl("partner") } returns "http://sender/old/versions"

        runBlocking { service.put(token = "serverToken", credentials = credentials, debugHeaders = emptyMap()) }

        coVerify(exactly = 1) { partnerRepository.savePartnerUrl("partner", versionsUrl) }
    }

    @Test
    fun `post with an unknown token does not save any url`() {
        expectThrows<OcpiClientInvalidParametersException> {
            service.post(token = "unknown", credentials = credentials, debugHeaders = emptyMap())
        }

        coVerify(exactly = 0) { partnerRepository.savePartnerUrl(any(), any()) }
    }

    @Test
    fun `post by a client already registered does not save any url`() {
        coEvery { partnerRepository.getPartnerIdByCredentialsServerToken("serverToken") } returns "partner"
        coEvery { partnerRepository.getCredentialsClientToken("partner") } returns "clientToken"

        expectThrows<OcpiClientMethodNotAllowedException> {
            service.post(token = "serverToken", credentials = credentials, debugHeaders = emptyMap())
        }

        coVerify(exactly = 0) { partnerRepository.savePartnerUrl(any(), any()) }
    }

    @Test
    fun `put by a client not registered yet does not save any url`() {
        coEvery { partnerRepository.getPartnerIdByCredentialsTokenA("tokenA") } returns "partner"

        expectThrows<OcpiClientMethodNotAllowedException> {
            service.put(token = "tokenA", credentials = credentials, debugHeaders = emptyMap())
        }

        coVerify(exactly = 0) { partnerRepository.savePartnerUrl(any(), any()) }
    }

    private fun transportClientBuilder(): TransportClientBuilder {
        val builder = mockk<TransportClientBuilder>()
        coEvery { builder.build(any(), any()) } answers {
            val body = if (firstArg<String>() == versionsUrl) versionsBody else versionDetailsBody
            mockk<TransportClient> { coEvery { send(any()) } returns HttpResponse(HttpStatus.OK, body) }
        }
        return builder
    }
}
