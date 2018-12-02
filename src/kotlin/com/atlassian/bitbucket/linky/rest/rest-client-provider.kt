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
import io.ktor.client.HttpClient
import io.ktor.client.features.observer.ResponseObserver
import io.ktor.client.response.readText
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
                httpClient = HttpClient() // TODO configure HTTP client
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
            httpClient = HttpClient() {
                ResponseObserver {
                    print(it.status.toString() + " ")
                    println(it.readText(Charsets.UTF_8))
                }
            }// TODO configure HTTP client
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
            httpClient = HttpClient() // TODO configure HTTP client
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
            passwordSafe.set(credentialsAttributes(cloud), Credentials(cloud.name, "$refreshToken$TOKENS_DELIMITER$accessTokenWithExpiry"))
        }
    }
}

open class BitbucketAuthenticationException(message: String) : RuntimeException(message)
class NoCredentialsException(message: String) : BitbucketAuthenticationException(message)
class NoOAuthConsumerException(message: String) : BitbucketAuthenticationException(message)
