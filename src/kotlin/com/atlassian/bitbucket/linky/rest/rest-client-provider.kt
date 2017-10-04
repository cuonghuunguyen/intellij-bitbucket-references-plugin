package com.atlassian.bitbucket.linky.rest

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.hosting.BitbucketServer
import com.atlassian.bitbucket.linky.rest.oauth.cloudOAuthConsumer
import com.atlassian.bitbucket.server.rest.BitbucketServerApi
import com.intellij.ide.passwordSafe.PasswordSafe

interface BitbucketRestClientProvider {
    fun bitbucketCloudRestClient(cloud: BitbucketCloud, authenticated: Boolean): BitbucketCloudApi
    fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi
}

class DefaultBitbucketRestClientProvider(private val passwordSafe: PasswordSafe) : BitbucketRestClientProvider {
    // TODO cache REST clients

    override fun bitbucketCloudRestClient(cloud: BitbucketCloud, authenticated: Boolean): BitbucketCloudApi {
        val bitbucketUrl = cloud.baseUri.toString()
        return if (!authenticated) {
            BitbucketCloudApi.guest(bitbucketUrl)
        } else {
            val accessToken = passwordSafe.getPassword(accessTokenCredentialAttributes(cloud))
            val refreshToken = passwordSafe.getPassword(refreshTokenCredentialAttributes(cloud))
                    ?: throw NoCredentialsException("No OAuth refresh key for Bitbucket Cloud ($bitbucketUrl)")

            BitbucketCloudApi.oAuth(bitbucketUrl, cloudOAuthConsumer(cloud), refreshToken, accessToken) { tokens ->
                passwordSafe.setPassword(accessTokenCredentialAttributes(cloud), tokens.accessToken)
                passwordSafe.setPassword(refreshTokenCredentialAttributes(cloud), tokens.refreshToken)
            }
        }
    }

    override fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi {
        return if (!authenticated) {
            BitbucketServerApi.guest(server.baseUri.toString())
        } else {
            throw UnsupportedOperationException("Authenticated Bitbucket Server REST API is not implemented")
        }
    }
}

class NoCredentialsException(message: String) : RuntimeException(message)
class NoOAuthConsumerException(message: String) : RuntimeException(message)
