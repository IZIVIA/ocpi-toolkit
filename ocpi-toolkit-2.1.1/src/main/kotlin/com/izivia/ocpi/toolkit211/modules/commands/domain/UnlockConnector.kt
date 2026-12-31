package com.izivia.ocpi.toolkit211.modules.commands.domain

import com.izivia.ocpi.toolkit211.common.CiString
import com.izivia.ocpi.toolkit211.common.URL

/**
 * @property responseUrl URL that the CommandResponse POST should be sent to. This URL might contain a unique ID to be
 * able to distinguish between UnlockConnector requests.
 */
data class UnlockConnector(
    val responseUrl: URL,
    val locationId: CiString,
    val evseUid: CiString,
    val connectorId: CiString,
)
