package com.izivia.ocpi.toolkit211.modules.commands.domain

import com.izivia.ocpi.toolkit211.common.CiString
import com.izivia.ocpi.toolkit211.common.URL
import com.izivia.ocpi.toolkit211.modules.tokens.domain.Token
import java.time.Instant

/**
 * @property responseUrl URL that the CommandResponse POST should be sent to. This URL might contain a unique ID to be
 * able to distinguish between ReserveNow requests.
 */
data class ReserveNow(
    val responseUrl: URL,
    val token: Token,
    val expiryDate: Instant,
    val reservationId: Int,
    val locationId: CiString,
    val evseUid: CiString?,
)
