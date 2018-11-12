package com.atlassian.bitbucket.linky.utils

import com.atlassian.bitbucket.linky.Constants
import com.atlassian.bitbucket.linky.UriScheme
import com.intellij.openapi.diagnostic.Logger
import org.jdom.Element
import java.net.URI
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.*

private val log = Logger.getInstance(Constants.LOGGER_NAME)

fun Element.getString(attributeName: String): String? = this.getAttributeValue(attributeName)

fun Element.getInt(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        if (it.isNotBlank()) it.toInt() else 0
    } catch (e: NumberFormatException) {
        log.warn("Malformed integer '$it' in the saved state")
        return null
    }
}

fun Element.getUri(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        URI.create(it)
    } catch (e: IllegalArgumentException) {
        log.warn("Malformed URI '$it' in the saved state")
        return null
    }
}

fun Element.getUriScheme(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        UriScheme.valueOf(it.toUpperCase())
    } catch (e: IllegalArgumentException) {
        log.warn("Unknown URI scheme '$it' in the saved state")
        return null
    }
}

fun Element.getUuid(attributeName: String) = this.getAttributeValue(attributeName)?.let {
    try {
        UUID.fromString(it)
    } catch (e: IllegalArgumentException) {
        log.warn("Malformed UUID '$it' in the saved state")
        return null
    }
}

fun Element.getTimestamp(attributeName: String, formatter: DateTimeFormatter) =
        this.getAttributeValue(attributeName)?.let {
            try {
                OffsetDateTime.parse(it, formatter)
            } catch (e: DateTimeParseException) {
                log.warn("Malformed timestamp '$it' in the saved state")
                return null
            }
        }
