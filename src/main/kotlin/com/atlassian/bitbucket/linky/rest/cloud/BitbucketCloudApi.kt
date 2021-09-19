package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.auth.Authentication
import com.atlassian.bitbucket.linky.rest.auth.Authentication.AccessToken
import com.atlassian.bitbucket.linky.rest.auth.Authentication.Basic
import com.atlassian.bitbucket.linky.rest.auth.Authentication.Guest
import com.atlassian.bitbucket.linky.rest.auth.Authentication.OAuth
import com.atlassian.bitbucket.linky.rest.auth.basicAuthInterceptor
import com.atlassian.bitbucket.linky.rest.cloud.config.defaultGson
import com.atlassian.bitbucket.linky.rest.cloud.oauth.BitbucketCloudOAuthApiImpl
import com.atlassian.bitbucket.linky.rest.cloud.oauth.OAuthInterceptors
import com.atlassian.bitbucket.linky.rest.pagination.Page
import com.github.kittinunf.fuel.core.FuelManager
import com.google.gson.Gson

interface BitbucketCloudApi {
    fun repository(repositoryId: RepositoryId): RepositoryApi
    fun snippets(workspaceId: String? = null): SnippetsApi
    fun ownUser(): OwnUserApi
}

typealias CloudPage<T> = Page<BitbucketCloudApi, T>

class BitbucketCloudApiConfig {
    var authentication: Authentication = Guest
}

class BitbucketCloudApiImpl(
    private val createFuel: () -> FuelManager = { FuelManager() },
    private val gson: Gson = defaultGson(),
    customConfig: BitbucketCloudApiConfig.() -> Unit = { }
) : BitbucketCloudApi {

    private val config = BitbucketCloudApiConfig().apply(customConfig)
    private val fuel = createFuel()

    init {
        with(config) {
            when (val auth = authentication) {
                is Basic -> {
                    fuel.addRequestInterceptor(basicAuthInterceptor(BitbucketCloud, auth))
                }
                is OAuth -> {
                    val oAuthApi = BitbucketCloudOAuthApiImpl(createFuel, gson) {
                        consumer = auth.consumer
                    }
                    val interceptors = OAuthInterceptors(oAuthApi, auth.tokenManager)
                    fuel.addRequestInterceptor(interceptors.requestInterceptor())
                    fuel.addResponseInterceptor(interceptors.responseInterceptor())
                }
                is AccessToken -> throw IllegalArgumentException("Bitbucket Cloud doesn't support access token authentication")
                else -> fuel
            }
        }
    }

    override fun ownUser(): OwnUserApi = DefaultOwnUserApi(fuel, gson)

    override fun repository(repositoryId: RepositoryId): RepositoryApi =
        RepositoryApiImpl(fuel, gson, repositoryId)

    override fun snippets(workspaceId: String?): SnippetsApi = SnippetsApiImpl(fuel, gson, workspaceId)
}
