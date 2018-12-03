package com.atlassian.bitbucket.linky.rest

import com.atlassian.bitbucket.cloud.rest.Authentication
import com.atlassian.bitbucket.cloud.rest.BitbucketCloud
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.oauth.*
import com.atlassian.bitbucket.linky.hosting.name
import com.atlassian.bitbucket.linky.rest.oauth.oAuthConsumer
import com.atlassian.bitbucket.server.rest.BitbucketServer
import com.atlassian.bitbucket.server.rest.BitbucketServerApi
import com.intellij.credentialStore.Credentials
import com.intellij.ide.passwordSafe.PasswordSafe
import com.intellij.util.net.HttpConfigurable
import com.intellij.util.net.ssl.CertificateManager
import io.ktor.client.HttpClient
import io.ktor.client.engine.apache.Apache
import io.ktor.http.Url
import org.apache.http.HttpHost
import org.apache.http.auth.AuthScope
import org.apache.http.auth.NTCredentials
import org.apache.http.auth.UsernamePasswordCredentials
import org.apache.http.client.config.AuthSchemes
import org.apache.http.impl.client.BasicCredentialsProvider
import java.time.Instant

interface BitbucketRestClientProvider {
    fun bitbucketCloudOAuthClient(cloud: BitbucketCloud): BitbucketCloudOAuthApi

    fun bitbucketCloudRestClient(cloud: BitbucketCloud, authenticated: Boolean): BitbucketCloudApi

    fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi
}

private const val TOKENS_DELIMITER = " : "
private const val ACCESS_TOKEN_EXPIRY_DELIMITER = " @ "

class DefaultBitbucketRestClientProvider(private val passwordSafe: PasswordSafe) : BitbucketRestClientProvider {
    // TODO cache REST clients

    override fun bitbucketCloudOAuthClient(cloud: BitbucketCloud): BitbucketCloudOAuthApi =
            BitbucketCloudOAuthApi {
                instance = cloud
                consumer = cloud.oAuthConsumer
                httpClient = createHttpClient(cloud.baseUrl)
                onOAuthTokensUpdate = { saveOAuthTokens(cloud, it) }
            }

    override fun bitbucketCloudRestClient(cloud: BitbucketCloud, authenticated: Boolean): BitbucketCloudApi {
        val auth = if (authenticated) {
            val tokens = getOAuthTokens(cloud)
                    ?: throw NoCredentialsException("No OAuth refresh key for Bitbucket Cloud ($cloud)")
            Authentication.OAuth(cloud.oAuthConsumer, tokens) { saveOAuthTokens(cloud, it) }
        } else {
            Authentication.Guest
        }

        return BitbucketCloudApi {
            instance = cloud
            authentication = auth
            httpClient = createHttpClient(cloud.apiBaseUrl)
        }
    }

    override fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi {
        val auth = if (authenticated) {
            throw UnsupportedOperationException("Authenticated Bitbucket Server REST API is not implemented")
        } else {
            com.atlassian.bitbucket.server.rest.Authentication.Guest
        }

        return BitbucketServerApi {
            instance = server
            authentication = auth
            httpClient = createHttpClient(server.apiBaseUrl)
        }
    }

    private fun getOAuthTokens(cloud: BitbucketCloud): OAuthTokens? {
        // Try to read from the new location
        val tokens = passwordSafe.getPassword(credentialsAttributes(cloud))
        return if (tokens == null) {
            // Try to read from the legacy location, in this case only read
            // refresh token since access token has very likely expired
            passwordSafe.getPassword(refreshTokenCredentialAttributes(cloud))
                    ?.let { RefreshTokenOnly(it) }
        } else {
            if (tokens.contains(TOKENS_DELIMITER)) {
                val refreshToken = tokens.substringBefore(TOKENS_DELIMITER)
                val accessTokenWithExpiry = tokens.substringAfter(TOKENS_DELIMITER)
                val accessToken = accessTokenWithExpiry.substringBefore(ACCESS_TOKEN_EXPIRY_DELIMITER)
                val expiry = Instant.ofEpochMilli(accessTokenWithExpiry.substringAfter(ACCESS_TOKEN_EXPIRY_DELIMITER).toLong())
                RefreshAndAccessTokens(refreshToken, AccessToken(accessToken, expiry))
            } else {
                RefreshTokenOnly(tokens)
            }
        }
    }

    private fun saveOAuthTokens(cloud: BitbucketCloud, tokens: RefreshAndAccessTokens) {
        // TODO Production and Staging override each other
        with(tokens) {
            val accessTokenWithExpiry =
                    "${accessToken.value}$ACCESS_TOKEN_EXPIRY_DELIMITER${accessToken.expiresAt.toEpochMilli()}"
            passwordSafe.set(credentialsAttributes(cloud),
                    Credentials(cloud.name, "$refreshToken$TOKENS_DELIMITER$accessTokenWithExpiry"))
        }
    }

    private fun createHttpClient(baseUrl: Url): HttpClient =
            HttpClient(Apache) {
                followRedirects = true

                engine {
                    sslContext = CertificateManager.getInstance().sslContext
                    customizeClient {
                        // Setup algorithm copied from com.intellij.util.net.IdeHttpClientHelpers.ApacheHttpClient4
                        val httpConfig = HttpConfigurable.getInstance()
                        if (httpConfig.USE_HTTP_PROXY && httpConfig.isHttpProxyEnabledForUrl(baseUrl.toString())) {
                            val proxyHost = httpConfig.PROXY_HOST ?: ""
                            val proxyPort = httpConfig.PROXY_PORT
                            setProxy(HttpHost(proxyHost, proxyPort))

                            if (httpConfig.PROXY_AUTHENTICATION) {
                                val proxyLogin = httpConfig.proxyLogin ?: ""
                                val proxyPassword = httpConfig.plainProxyPassword ?: ""
                                setDefaultCredentialsProvider(BasicCredentialsProvider().apply {
                                    val ntlmUserPassword = "${proxyLogin.replace('\\', '/')}:$proxyPassword"
                                    setCredentials(AuthScope(proxyHost, proxyPort, AuthScope.ANY_REALM, AuthSchemes.NTLM),
                                            NTCredentials(ntlmUserPassword))
                                    setCredentials(AuthScope(proxyHost, proxyPort), UsernamePasswordCredentials(proxyLogin, proxyPassword))
                                })
                            }
                        }
                    }
                }
            }

}

open class BitbucketAuthenticationException(message: String) : RuntimeException(message)
class NoCredentialsException(message: String) : BitbucketAuthenticationException(message)
class NoOAuthConsumerException(message: String) : BitbucketAuthenticationException(message)
