package com.izivia.ocpi.toolkit.transport.domain

import org.apache.logging.log4j.Level
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.core.LogEvent
import org.apache.logging.log4j.core.Logger
import org.apache.logging.log4j.core.appender.AbstractAppender
import org.apache.logging.log4j.core.config.Configurator
import org.apache.logging.log4j.core.config.Property
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import strikt.api.expectThat
import strikt.assertions.contains
import strikt.assertions.hasSize
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo

class ParseHttpStatusTest {

    @ParameterizedTest
    @EnumSource(HttpStatus::class)
    fun `known codes are returned as is, without any log`(status: HttpStatus) {
        val logs = captureLogs { expectThat(parseHttpStatus(status.code)).isEqualTo(status) }

        expectThat(logs).isEmpty()
    }

    @ParameterizedTest
    @CsvSource(
        // unknown code of a known class: x00 of the class
        "104, CONTINUE",
        "199, CONTINUE",
        "299, OK",
        "399, MULTIPLE_CHOICES",
        "418, BAD_REQUEST",
        "499, BAD_REQUEST",
        "520, INTERNAL_SERVER_ERROR",
        "599, INTERNAL_SERVER_ERROR",
        // outside 100-599: server error
        "-1, INTERNAL_SERVER_ERROR",
        "0, INTERNAL_SERVER_ERROR",
        "99, INTERNAL_SERVER_ERROR",
        "600, INTERNAL_SERVER_ERROR",
    )
    fun `unknown codes fall back to a known status and the original code is logged`(code: Int, expected: HttpStatus) {
        val logs = captureLogs { expectThat(parseHttpStatus(code)).isEqualTo(expected) }

        expectThat(logs).hasSize(1)
        expectThat(logs.single()) {
            get { level }.isEqualTo(Level.WARN)
            get { message.formattedMessage }.contains("HTTP status code $code,").contains(expected.name)
        }
    }

    private fun captureLogs(block: () -> Unit): List<LogEvent> {
        val events = mutableListOf<LogEvent>()
        val appender = object : AbstractAppender("capture", null, null, true, Property.EMPTY_ARRAY) {
            override fun append(event: LogEvent) {
                events += event.toImmutable()
            }
        }
        val logger = LogManager.getLogger(HttpStatus::class.java) as Logger
        // without configuration, log4j only enables the ERROR level
        Configurator.setLevel(logger, Level.WARN)
        appender.start()
        logger.addAppender(appender)
        try {
            block()
        } finally {
            logger.removeAppender(appender)
            appender.stop()
        }
        return events
    }
}
