package com.izivia.ocpi.toolkit211.modules.tariff.repositories

import com.izivia.ocpi.toolkit211.modules.tariff.domain.Tariff
import com.izivia.ocpi.toolkit211.modules.tariff.domain.TariffPartial

interface TariffEmspRepository {

    suspend fun getTariff(countryCode: String, partyId: String, tariffId: String): Tariff?

    suspend fun putTariff(countryCode: String, partyId: String, tariffId: String, tariff: Tariff): Tariff

    /**
     * Updates only the fields that are present in [tariff], the others are unchanged.
     *
     * @return the updated Tariff, or null if there is no such Tariff
     */
    suspend fun patchTariff(countryCode: String, partyId: String, tariffId: String, tariff: TariffPartial): Tariff?

    suspend fun deleteTariff(countryCode: String, partyId: String, tariffId: String)
}
