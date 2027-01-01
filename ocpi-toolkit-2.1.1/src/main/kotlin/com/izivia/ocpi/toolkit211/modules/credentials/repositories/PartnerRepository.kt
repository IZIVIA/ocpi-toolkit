package com.izivia.ocpi.toolkit211.modules.credentials.repositories

import com.izivia.ocpi.toolkit211.modules.credentials.domain.CredentialsDetails
import com.izivia.ocpi.toolkit211.modules.versions.domain.Endpoint
import com.izivia.ocpi.toolkit211.modules.versions.domain.Version

/**
 * **Note about tokens:**
 * The Credentials Token A is used by the sender to communicate with the receiver (only when initiating registration).
 * After registration, it is invalidated.
 *
 * Then, there are two tokens, and the token to use is specified by the registration process.
 * - When you are the receiver during registration:
 *   - OCPI Token B is the client token, the one you have to use to send requests
 *   - OCPI Token C is the server token, the one you have to use to check if requests are properly authenticated
 * - When you are the sender during registration:
 *   - OCPI Token B is the server token, the one you have to use to check if requests are properly authenticated
 *   - OCPI Token C is the client token, the one you have to use to send requests
 *
 * This is why we do not use OCPI's token B and token C naming. According to who you are in the registration process,
 * you have to use a different token. Using "Client Token" and "Server Token" simplifies that process of picking the
 * right token for the right operation.
 */
interface PartnerRepository {

    /**
     * When calling a partner, the http client has to be authenticated. This method is called to retrieve the
     * token A for a given partner identified by an id value.
     *
     * The token A is only used during registration process.
     *
     * @param partnerId, identifies uniquely the partner
     * @return the token A, if found, null otherwise
     */
    suspend fun getCredentialsTokenA(partnerId: String): String?

    /**
     * When calling a partner, the http client has to be authenticated. This method is called to retrieve the
     * client token for a given partner identified by an id value.
     *
     * @param partnerId, identifies uniquely the partner
     * @return the client token, if found, null otherwise
     */
    suspend fun getCredentialsClientToken(partnerId: String): String?

    /**
     * A partner has to use its server token to communicate with us. On first registration, the token used is the token
     * A. This method is called to check if the token A of a partner is valid.
     *
     * @param credentialsTokenA the token of a partner
     * @return true if the token is valid (exists), false otherwise
     */
    suspend fun isCredentialsTokenAValid(credentialsTokenA: String): Boolean

    /**
     * A partner has to use its server token to communicate with us. This method is called to check if the token of a
     * partner is valid.
     *
     * @param credentialsServerToken the token of a partner
     * @return true if the token is valid (exists), false otherwise
     */
    suspend fun isCredentialsServerTokenValid(credentialsServerToken: String): Boolean

    /**
     * Used to find a partner url by its identifier.
     *
     * @param partnerId, identifies uniquely the partner
     * @return the partner url
     */
    suspend fun getPartnerUrl(partnerId: String): String?

    /**
     * Used to find a partner url by its server token. Basically used to retrieve all the partner information
     * from the token in a request.
     *
     * @param credentialsServerToken the server token, the one partners use to communicate
     * @return the partner url
     */
    suspend fun getPartnerUrlByCredentialsServerToken(credentialsServerToken: String): String?

    /**
     * Used to find a partner id by its server token. Basically used to retrieve all the partner information
     * from the token in a request.
     *
     * @param credentialsServerToken the server token, the one partners use to communicate
     * @return the partner id
     */
    suspend fun getPartnerIdByCredentialsServerToken(credentialsServerToken: String): String?

    /**
     * Used to find a partner id by its token A. Basically used to retrieve all the partner information
     * from the token in a request.
     *
     * @param credentialsTokenA the token of a partner
     * @return the partner id
     */
    suspend fun getPartnerIdByCredentialsTokenA(credentialsTokenA: String): String?

    /**
     * Used to get available endpoints for a given partner identified by an id value.
     *
     * @param partnerId, identifies uniquely the partner
     * @return the list of available endpoints for the given partner
     */
    suspend fun getEndpoints(partnerId: String): List<Endpoint>

    /**
     * Used to get used version for a given partner identified by an id value.
     *
     * @param partnerId, identifies uniquely the partner
     * @return the currently used version for the given partner or null
     */
    suspend fun getVersion(partnerId: String): Version?

    /**
     * Used to save the /versions url given by a partner in its credentials, when it registers (POST) or updates its
     * credentials (PUT). It replaces the url previously saved for this partner, if any.
     *
     * It is the url that [getPartnerUrl] must return afterwards. The partner id must not change when the url does.
     *
     * @param partnerId, identifies uniquely the partner
     * @param partnerUrl the /versions url of the partner
     * @return the updated partner url
     */
    suspend fun savePartnerUrl(partnerId: String, partnerUrl: String): String

    /**
     * Used to save credentials details given by a partner during registration or update.
     *
     * @param partnerId, identifies uniquely the partner
     * @param credentialsDetails the partner's credentials details
     * @return the updated credentials details
     */
    suspend fun saveCredentialsDetails(partnerId: String, credentialsDetails: CredentialsDetails): CredentialsDetails

    /**
     * Used to save available version for a given partner identified by an id value.
     *
     * @param partnerId, identifies uniquely the partner
     * @param version Version
     * @return the updated version
     */
    suspend fun saveVersion(partnerId: String, version: Version): Version

    /**
     * Used to save endpoints for a given partner identified by an id value.
     *
     * @param partnerId, identifies uniquely the partner
     * @param endpoints List<Endpoint>
     * @return List<Endpoint> the updated list of endpoints
     */
    suspend fun saveEndpoints(partnerId: String, endpoints: List<Endpoint>): List<Endpoint>

    /**
     * Called to save the client token for a given partner identified by an id value..
     *
     * This token is the one that will be used to communicate with the partner.
     * For context in OCPI, on registration, this token is:
     * - if you are the receiver: token B
     * - if you are the sender: token C
     *
     * @param partnerId, identifies uniquely the partner
     * @param credentialsClientToken String
     * @return the credentialsClientToken
     */
    suspend fun saveCredentialsClientToken(partnerId: String, credentialsClientToken: String): String

    /**
     * Called to save the server token for a given partner identified by an id value.
     *
     * This token is the one that the partner will use to communicate. So it is this token that has to be used to check
     * if requests are properly authenticated.
     *
     * For context in OCPI, on registration, this token is:
     * - if you are the receiver: token C
     * - if you are the sender: token B
     *
     * @param partnerId identifies uniquely the partner
     * @param credentialsServerToken String
     * @return the credentialsServerToken
     */
    suspend fun saveCredentialsServerToken(partnerId: String, credentialsServerToken: String): String

    /**
     * Called once registration is done for a given partner identified by an id value..
     *
     * The token A has to be invalidated.
     *
     * @param partnerId, identifies uniquely the partner
     * @return true if it was a success, false otherwise
     */
    suspend fun invalidateCredentialsTokenA(partnerId: String): Boolean

    /**
     * Called when a partner asks to unregister itself.
     *
     * It has to invalidate **ONLY clientToken**. ServerToken must stay valid because the partner can still use it.
     *
     * @param partnerId, identifies uniquely the partner
     * @return true if it was a success, false otherwise
     */
    suspend fun invalidateCredentialsClientToken(partnerId: String): Boolean

    /**
     * Called when your system unregisters from a partner.
     *
     * It has to invalidate **ONLY serverToken**. ClientToken must stay valid because your system can still use it
     * to communicate with the partner.
     *
     * @param partnerId, identifies uniquely the partner
     * @return true if it was a success, false otherwise
     */
    suspend fun invalidateCredentialsServerToken(partnerId: String): Boolean
}
