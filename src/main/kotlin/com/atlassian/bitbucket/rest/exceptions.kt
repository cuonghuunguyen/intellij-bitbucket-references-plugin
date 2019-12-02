package com.atlassian.bitbucket.rest

import com.github.kittinunf.fuel.core.FuelError
import com.github.kittinunf.fuel.core.HttpException
import javax.net.ssl.SSLException

open class BitbucketRestException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

open class BadResponseCodeException(val statusCode: Int, val statusText: String, val endpointName: String) :
    BitbucketRestException("Got response with $statusCode ($statusText) for $endpointName endpoint")

class UnauthorizedException(
    endpointName: String,
    statusText: String = "Unauthorized"
) : BadResponseCodeException(401, statusText, endpointName)


class ForbiddenException(
    endpointName: String,
    statusText: String = "Forbidden"
) : BadResponseCodeException(403, statusText, endpointName)


class NotFoundException(
    endpointName: String,
    statusText: String = "Not Found"
) : BadResponseCodeException(404, statusText, endpointName)


class MalformedResponseException : BitbucketRestException("Failed to parse response JSON")


fun FuelError.mapException(endpointName: String) =
    when (exception) {
        is HttpException ->
            with(response) {
                when (statusCode) {
                    401 -> UnauthorizedException(endpointName, responseMessage)
                    403 -> ForbiddenException(endpointName, responseMessage)
                    404 -> NotFoundException(endpointName, responseMessage)
                    else -> BadResponseCodeException(statusCode, responseMessage, endpointName)
                }
            }
        is SSLException -> BitbucketRestException("SSL error", exception)
        is IllegalStateException -> MalformedResponseException()
        else -> BitbucketRestException("Unrecognised Bitbucket client error", exception)
    }
