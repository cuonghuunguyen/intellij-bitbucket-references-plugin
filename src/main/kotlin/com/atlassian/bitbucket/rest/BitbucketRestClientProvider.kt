package com.atlassian.bitbucket.rest

import com.atlassian.bitbucket.rest.auth.Authentication.*
import com.atlassian.bitbucket.rest.auth.OAuthTokens.RefreshTokenOnly
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud
import com.atlassian.bitbucket.rest.cloud.BitbucketCloudApi
import com.atlassian.bitbucket.rest.cloud.BitbucketCloudApiImpl
import com.atlassian.bitbucket.rest.cloud.config.OAuth3LOConfigurer
import com.atlassian.bitbucket.rest.cloud.config.RefreshTokenHolder
import com.atlassian.bitbucket.rest.cloud.config.oAuthConsumer
import com.atlassian.bitbucket.rest.server.BitbucketServer
import com.atlassian.bitbucket.rest.server.BitbucketServerApi
import com.atlassian.bitbucket.rest.server.BitbucketServerApiImpl
import com.atlassian.bitbucket.rest.server.config.PersonalAccessTokenConfigurer
import com.atlassian.bitbucket.rest.server.config.PersonalAccessTokenHolder
import java.util.concurrent.CompletableFuture

interface BitbucketRestClientProvider {
    fun bitbucketCloudRestClient(
        cloud: BitbucketCloud,
        authenticatedActionDescription: String? = null
    ): CompletableFuture<BitbucketCloudApi?>

    fun bitbucketServerRestClient(
        server: BitbucketServer,
        authenticatedActionDescription: String? = null
    ): CompletableFuture<BitbucketServerApi?>
}

class DefaultBitbucketRestClientProvider(
    private val refreshTokenHolder: RefreshTokenHolder,
    private val oAuth3LOConfigurer: OAuth3LOConfigurer,
    private val personalAccessTokenHolder: PersonalAccessTokenHolder,
    private val personalAccessTokenConfigurer: PersonalAccessTokenConfigurer
) : BitbucketRestClientProvider {

    override fun bitbucketCloudRestClient(
        cloud: BitbucketCloud,
        authenticatedActionDescription: String?
    ): CompletableFuture<BitbucketCloudApi?> {
        val maybeAuth = if (authenticatedActionDescription != null) {
            oAuthAuthentication(cloud, authenticatedActionDescription)
        } else {
            CompletableFuture.completedFuture(Guest)
        }

        return maybeAuth.thenApply {
            it?.let { auth ->
                BitbucketCloudApiImpl(
                    createFuel = { configureFuelHttpClient(cloud.baseUrl) }
                ) {
                    instance = cloud
                    authentication = auth
                }
            }
        }
    }

    override fun bitbucketServerRestClient(
        server: BitbucketServer,
        authenticatedActionDescription: String?
    ): CompletableFuture<BitbucketServerApi?> {
        val maybeAuth = if (authenticatedActionDescription != null) {
            accessTokenAuthentication(server, authenticatedActionDescription)
        } else {
            CompletableFuture.completedFuture(Guest)
        }

        return maybeAuth.thenApply {
            it?.let { auth ->
                BitbucketServerApiImpl(
                    createFuel = { configureFuelHttpClient(server.baseUrl) }
                ) {
                    instance = server
                    authentication = auth
                }
            }
        }
    }

    private fun oAuthAuthentication(cloud: BitbucketCloud, actionDescription: String): CompletableFuture<OAuth?> {
        val refreshToken = refreshTokenHolder.getRefreshToken(cloud)
        val maybeTokens = if (refreshToken == null) {
            oAuth3LOConfigurer.configureOAuth3LO(cloud, actionDescription)
        } else {
            CompletableFuture.completedFuture(RefreshTokenOnly(refreshToken))
        }
        return maybeTokens.thenApply { tokens ->
            tokens?.let {
                OAuth(cloud.oAuthConsumer, it) { newTokens ->
                    refreshTokenHolder.saveRefreshToken(cloud, newTokens.refreshToken)
                }
            }
        }
    }

    private fun accessTokenAuthentication(
        server: BitbucketServer,
        actionDescription: String
    ): CompletableFuture<AccessToken?> {
        val accessToken = personalAccessTokenHolder.getPersonalAccessToken(server)
        val maybeToken = if (accessToken == null) {
            personalAccessTokenConfigurer.configurePersonalAccessToken(server, actionDescription)
        } else {
            CompletableFuture.completedFuture(accessToken)
        }
        return maybeToken.thenApply { token ->
            token?.let { AccessToken(it) }
        }
    }
}

open class BitbucketAuthenticationException(message: String) : RuntimeException(message)
class NoOAuthConsumerException(message: String) : BitbucketAuthenticationException(message)
