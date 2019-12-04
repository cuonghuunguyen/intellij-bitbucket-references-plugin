package com.atlassian.bitbucket.rest.server

import com.atlassian.bitbucket.rest.PullRequest
import com.atlassian.bitbucket.rest.auth.Authentication
import com.atlassian.bitbucket.rest.auth.Authentication.Guest
import com.atlassian.bitbucket.rest.cloud.BitbucketCloudApi
import com.atlassian.bitbucket.rest.pagination.Page
import java.lang.IllegalArgumentException
import java.net.URI
import java.util.concurrent.CompletableFuture

interface BitbucketServerApi {
    fun personalAccessTokens(username: String): PersonalAccessTokensApi
    fun repository(repositoryId: RepositoryId): RepositoryApi
    fun testConnectivity(): ConnectivityTestApi
}

typealias ServerPage<T> = Page<BitbucketServerApi, T>

interface RepositoryApi {
    fun commit(commit: String): CommitApi
}

class BitbucketServerApiConfig {
    lateinit var instance: BitbucketServer
    var authentication: Authentication = Guest
}

data class BitbucketServer(val baseUrl: URI) {
    val hostname: String = baseUrl.host
    val apiBaseUrl: URI = baseUrl

    init {
        if (!baseUrl.path.endsWith('/')) {
            throw IllegalArgumentException("The URL path should end with a slash")
        }
    }
}

data class RepositoryId(val project: String, val slug: String) {
    val urlPresentation = "projects/$project/repos/$slug"
    val displayPresentation = "$project/$slug"
}
