package com.izivia.ocpi.toolkit211.modules.commands.domain

import com.izivia.ocpi.toolkit211.common.CiString
import com.izivia.ocpi.toolkit211.common.URL

/**
 * @property responseUrl URL that the CommandResponse POST should be sent to. This URL might contain a unique ID to be
 * able to distinguish between StopSession requests.
 */
data class StopSession(
    val responseUrl: URL,
    val sessionId: CiString,
)
