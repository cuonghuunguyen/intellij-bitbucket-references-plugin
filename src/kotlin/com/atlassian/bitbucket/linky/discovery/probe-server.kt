package com.atlassian.bitbucket.linky.discovery

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.UriScheme
import com.atlassian.bitbucket.linky.UriScheme.GIT
import com.atlassian.bitbucket.linky.UriScheme.SSH
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.server.rest.BitbucketServer
import com.atlassian.bitbucket.server.rest.BitbucketServerRestClientException
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import java.time.Duration

private val log = Logger.getInstance(LOGGER_NAME)
private val probeTimeout = Duration.ofSeconds(10)

interface BitbucketServerProbe {
    suspend fun probeBitbucketServer(detectedScheme: UriScheme,
                                     detectedHost: String,
                                     detectedPort: Int,
                                     detectedApplicationPath: String): BitbucketServer?
}

class DefaultBitbucketServerProbe : BitbucketServerProbe {

    override suspend fun probeBitbucketServer(detectedScheme: UriScheme,
                                              detectedHost: String,
                                              detectedPort: Int,
                                              detectedApplicationPath: String): BitbucketServer? {
        val appPath = if (detectedApplicationPath.isEmpty()) "/" else detectedApplicationPath
        for (it in candidates(detectedScheme, detectedHost, detectedPort, appPath)) {
            val server = probe(it)
            if (server != null) {
                return server
            }
        }
        return null
    }

    private fun candidates(detectedScheme: UriScheme,
                           detectedHost: String,
                           detectedPort: Int,
                           detectedPath: String): List<Url> {
        val candidateProtocols = when (detectedScheme) {
            SSH, GIT -> listOf(URLProtocol.HTTPS, URLProtocol.HTTP)
            else -> listOf(detectedScheme.toUrlProtocol())
        }

        return candidateProtocols.flatMap { protocol ->
            listOf(-1, detectedPort)
                    .distinct()
                    .map { port ->
                        URLBuilder().apply {
                            this.protocol = protocol
                            this.host = detectedHost
                            if (port > 0) {
                                this.port = port
                            }
                            this.encodedPath = detectedPath
                        }.build()
                    }
        }
    }

    private suspend fun probe(url: Url): BitbucketServer? = coroutineScope {
        log.debug("Probing for Bitbucket Server at '$url")
        try {
            val restClientProvider = service<BitbucketRestClientProvider>()
            val server = BitbucketServer(url)
            val api = restClientProvider.bitbucketServerRestClient(server, false)

            withTimeout(probeTimeout.toMillis()) {
                api.testConnectivity().unauthenticatedResource()
                server
            }
        } catch (e: BitbucketServerRestClientException) {
            log.debug("Didn't find Bitbucket Server at candidate url '$url'", e)
            null
        } catch (e: TimeoutCancellationException) {
            log.debug("Timeout [${probeTimeout.seconds}s] exceeded while trying Bitbucket Server candidate url '$url'")
            null
        } catch (e: Throwable) {
            log.error(e)
            null
        }
    }
}
