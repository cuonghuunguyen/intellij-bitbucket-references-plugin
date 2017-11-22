package com.atlassian.bitbucket.linky.discovery

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.UriScheme
import com.atlassian.bitbucket.linky.UriScheme.*
import com.intellij.openapi.diagnostic.Logger
import okhttp3.HttpUrl
import java.util.concurrent.TimeUnit

private val log = Logger.getInstance(LOGGER_NAME)

interface BitbucketCloudProbe {
    fun probeBitbucketCloud(detectedScheme: UriScheme,
                            detectedHost: String,
                            detectedPort: Int): BitbucketCloudInstance?
}

class DefaultBitbucketCloudProbe : BitbucketCloudProbe {
    override fun probeBitbucketCloud(detectedScheme: UriScheme,
                                     detectedHost: String,
                                     detectedPort: Int): BitbucketCloudInstance? {
        val candidates = candidates(detectedScheme, detectedHost, detectedPort)
        return candidates
                .mapNotNull { bitbucketCloud(it) }
                .firstOrNull()
    }

    private fun candidates(detectedScheme: UriScheme,
                           detectedHost: String,
                           detectedPort: Int): List<HttpUrl> =
            listOf(HTTPS, HTTP)
                    .filter { if (detectedScheme in arrayOf(SSH, GIT)) true else it == detectedScheme }
                    .flatMap { scheme ->
                        listOf(-1, detectedPort)
                                .distinct()
                                .map { port ->
                                    val urlBuilder = HttpUrl.Builder()
                                            .scheme(scheme.toString())
                                            .host(detectedHost)
                                    if (port > 0) {
                                        urlBuilder.port(port)
                                    }
                                    urlBuilder.build()
                                }
                    }

    private fun bitbucketCloud(url: HttpUrl): BitbucketCloudInstance? {
        return try {
            log.debug("Probing for Bitbucket Cloud at '$url")
            val maybeCloud = BitbucketCloudInstance.forUrl(url)
            BitbucketCloudApi.guest(maybeCloud, debug = log.isDebugEnabled)
                    .testConnectivity()
                    .unauthenticated()
                    .await(3, TimeUnit.SECONDS)

            // TODO detect whether it is Prod or Staging and return it instead
            return maybeCloud
        } catch (e: RuntimeException) {
            log.debug("Error while checking Bitbucket Cloud candidate url '${url.toString()}", e)
            return null
        }
    }
}
