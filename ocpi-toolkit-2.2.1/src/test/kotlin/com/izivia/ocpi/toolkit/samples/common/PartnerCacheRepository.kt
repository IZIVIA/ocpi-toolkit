package com.izivia.ocpi.toolkit.samples.common

import com.izivia.ocpi.toolkit.modules.credentials.domain.CredentialRole
import com.izivia.ocpi.toolkit.modules.credentials.repositories.PartnerRepository
import com.izivia.ocpi.toolkit.modules.versions.domain.Endpoint
import com.izivia.ocpi.toolkit.modules.versions.domain.Version

open class PartnerCacheRepository : PartnerRepository {
    val partners = mutableListOf<Partner>()

    private fun List<Partner>.getOrDefault(partnerId: String, partner: Partner): Partner =
        partners[partnerId] ?: partner

    private operator fun List<Partner>.get(partnerId: String): Partner? =
        partners.firstOrNull { it.partnerId == partnerId }

    private operator fun List<Partner>.set(partnerId: String, partner: Partner) {
        partners.removeAll { it.partnerId == partnerId }
        partners.add(partner)
    }

    override suspend fun savePartnerUrl(partnerId: String, partnerUrl: String): String = partners
        .getOrDefault(partnerId, Partner(partnerId = partnerId))
        .copy(url = partnerUrl)
        .also { partners[it.partnerId!!] = it }
        .let { it.url!! }

    override suspend fun saveCredentialsRoles(
        partnerId: String,
        credentialsRoles: List<CredentialRole>,
    ): List<CredentialRole> = partners
        .getOrDefault(partnerId, Partner(partnerId = partnerId))
        .copy(credentialsRoles = credentialsRoles)
        .also { partners[it.partnerId!!] = it }
        .credentialsRoles

    override suspend fun saveVersion(partnerId: String, version: Version): Version = partners
        .getOrDefault(partnerId, Partner(partnerId = partnerId))
        .copy(version = version)
        .also { partners[it.partnerId!!] = it }
        .let { it.version!! }

    override suspend fun saveEndpoints(partnerId: String, endpoints: List<Endpoint>): List<Endpoint> = partners
        .getOrDefault(partnerId, Partner(partnerId = partnerId))
        .copy(endpoints = endpoints)
        .also { partners[it.partnerId!!] = it }
        .let { it.endpoints!! }

    override suspend fun saveCredentialsClientToken(partnerId: String, credentialsClientToken: String): String =
        partners
            .getOrDefault(partnerId, Partner(partnerId = partnerId))
            .copy(clientToken = credentialsClientToken)
            .also { partners[it.partnerId!!] = it }
            .let { it.clientToken!! }

    override suspend fun saveCredentialsServerToken(partnerId: String, credentialsServerToken: String): String =
        partners
            .getOrDefault(partnerId, Partner(partnerId = partnerId))
            .copy(serverToken = credentialsServerToken)
            .also { partners[it.partnerId!!] = it }
            .let { it.serverToken!! }

    override suspend fun getCredentialsClientToken(partnerId: String): String? = partners[partnerId]?.clientToken

    override suspend fun getCredentialsTokenA(partnerId: String): String? = partners[partnerId]?.tokenA

    override suspend fun isCredentialsTokenAValid(credentialsTokenA: String): Boolean = partners
        .any { it.tokenA == credentialsTokenA }

    override suspend fun isCredentialsServerTokenValid(credentialsServerToken: String): Boolean = partners
        .any { it.serverToken == credentialsServerToken }

    override suspend fun getPartnerUrl(partnerId: String): String? = partners
        .firstOrNull { it.partnerId == partnerId }?.url

    override suspend fun getPartnerUrlByCredentialsServerToken(credentialsServerToken: String): String? = partners
        .firstOrNull { it.serverToken == credentialsServerToken }?.url

    override suspend fun getPartnerIdByCredentialsServerToken(credentialsServerToken: String): String? = partners
        .firstOrNull { it.serverToken == credentialsServerToken }?.partnerId

    override suspend fun getPartnerIdByCredentialsTokenA(credentialsTokenA: String): String? = partners
        .firstOrNull { it.tokenA == credentialsTokenA }?.partnerId

    override suspend fun getEndpoints(partnerId: String): List<Endpoint> = partners
        .firstOrNull { it.partnerId == partnerId }?.endpoints ?: emptyList()

    override suspend fun getVersion(partnerId: String): Version? = partners
        .firstOrNull { it.partnerId == partnerId }?.version

    override suspend fun invalidateCredentialsTokenA(partnerId: String): Boolean =
        partners
            .getOrDefault(partnerId, Partner(partnerId = partnerId))
            .copy(tokenA = null)
            .also { partners[it.partnerId!!] = it }
            .let { true }

    override suspend fun invalidateCredentialsClientToken(partnerId: String): Boolean =
        partners
            .getOrDefault(partnerId, Partner(partnerId = partnerId))
            .copy(clientToken = null)
            .also { partners[it.partnerId!!] = it }
            .let { true }

    override suspend fun invalidateCredentialsServerToken(partnerId: String): Boolean =
        partners
            .getOrDefault(partnerId, Partner(partnerId = partnerId))
            .copy(serverToken = null)
            .also { partners[it.partnerId!!] = it }
            .let { true }
}
