package com.atlassian.bitbucket.linky.rest

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.oauth.BitbucketCloudOAuthApi
import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.hosting.BitbucketServer
import com.atlassian.bitbucket.linky.hosting.baseUri
import com.atlassian.bitbucket.linky.rest.oauth.oAuthConsumer
import com.atlassian.bitbucket.server.rest.BitbucketServerApi
import com.intellij.ide.passwordSafe.PasswordSafe
import com.intellij.openapi.diagnostic.Logger

private val log = Logger.getInstance(LOGGER_NAME)

interface BitbucketRestClientProvider {
    fun bitbucketCloudOAuthClient(cloud: BitbucketCloudInstance): BitbucketCloudOAuthApi

    fun bitbucketCloudRestClient(cloud: BitbucketCloudInstance, authenticated: Boolean): BitbucketCloudApi
    fun bitbucketCloudAuthenticatedUsername(cloud: BitbucketCloudInstance): String

    fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi
}

class DefaultBitbucketRestClientProvider(private val passwordSafe: PasswordSafe) : BitbucketRestClientProvider {
    // TODO cache REST clients

    override fun bitbucketCloudOAuthClient(cloud: BitbucketCloudInstance): BitbucketCloudOAuthApi {
        val oAuthClientCloud = convertCloud(cloud)
        return BitbucketCloudOAuthApi.create(oAuthClientCloud, oAuthClientCloud.oAuthConsumer)
    }

    override fun bitbucketCloudRestClient(cloud: BitbucketCloudInstance, authenticated: Boolean): BitbucketCloudApi {
        val restClientCloud = convertCloud(cloud)
        val debug = log.isDebugEnabled
        return if (!authenticated) {
            BitbucketCloudApi.guest(restClientCloud, debug)
        } else {
            val oAuthConsumer = restClientCloud.oAuthConsumer
            val accessToken = passwordSafe.getPassword(accessTokenCredentialAttributes(cloud))
            val refreshToken = passwordSafe.getPassword(refreshTokenCredentialAttributes(cloud))
                    ?: throw NoCredentialsException("No OAuth refresh key for Bitbucket Cloud ($cloud)")

            BitbucketCloudApi.oAuth(restClientCloud, debug, oAuthConsumer, refreshToken, accessToken) { tokens ->
                passwordSafe.setPassword(accessTokenCredentialAttributes(cloud), tokens.accessToken)
                passwordSafe.setPassword(refreshTokenCredentialAttributes(cloud), tokens.refreshToken)
            }
        }
    }

    override fun bitbucketCloudAuthenticatedUsername(cloud: BitbucketCloudInstance): String =
            passwordSafe.getPassword(usernameCredentialAttributes(cloud))
                    ?: throw NoCredentialsException("No authenticated username for Bitbucket Cloud ($cloud)")

    override fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi {
        return if (!authenticated) {
            BitbucketServerApi.guest(server.baseUri.toString())
        } else {
            throw UnsupportedOperationException("Authenticated Bitbucket Server REST API is not implemented")
        }
    }

    private fun convertCloud(cloud: BitbucketCloudInstance) = BitbucketCloudInstance.forUrl(cloud.baseUri)
}

open class BitbucketAuthenticationException(message: String) : RuntimeException(message)
class NoCredentialsException(message: String) : BitbucketAuthenticationException(message)
class NoOAuthConsumerException(message: String) : BitbucketAuthenticationException(message)
