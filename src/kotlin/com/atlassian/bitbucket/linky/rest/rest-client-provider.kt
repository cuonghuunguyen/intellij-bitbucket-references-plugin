package com.atlassian.bitbucket.linky.rest

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthConsumer
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.hosting.BitbucketServer
import com.atlassian.bitbucket.server.rest.BitbucketServerApi
import com.intellij.credentialStore.CredentialStore

interface BitbucketRestClientProvider {
    fun bitbucketCloudRestClient(cloud: BitbucketCloud, authenticated: Boolean): BitbucketCloudApi
    fun bitbucketServerRestClient(server: BitbucketServer, authenticated: Boolean): BitbucketServerApi
}

class DefaultBitbucketRestClientProvider(private val credentialsStore: CredentialStore) : BitbucketRestClientProvider {

    override fun bitbucketCloudRestClient(cloud: BitbucketCloud, authenticated: Boolean): BitbucketCloudApi {
        val bitbucketUrl = cloud.baseUri.toString()
        return if (!authenticated) {
            BitbucketCloudApi.guest(bitbucketUrl)
        } else {
            val accessToken = credentialsStore.getPassword(accessTokenCredentialAttributes(cloud))
            val refreshToken = credentialsStore.getPassword(refreshTokenCredentialAttributes(cloud))
                    ?: throw NoCredentialsException("No OAuth refresh key for Bitbucket Cloud ($bitbucketUrl)")
            BitbucketCloudApi.oAuth(bitbucketUrl, CloudOAuthConsumer, refreshToken, accessToken) { tokens ->
                credentialsStore.setPassword(accessTokenCredentialAttributes(cloud), tokens.accessToken)
                credentialsStore.setPassword(refreshTokenCredentialAttributes(cloud), tokens.refreshToken)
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

private object CloudOAuthConsumer : OAuthConsumer {
    override val id: String
        get() = "WuCc3RmCsHYjWNfFzC"
    override val secret: String
        get() = "S6DKhcxYHzPvNTuUkySnJUy7aCDNcW3y"
}
