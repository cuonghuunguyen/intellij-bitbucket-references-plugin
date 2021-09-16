package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.auth.Authentication
import com.atlassian.bitbucket.linky.rest.auth.Authentication.Guest
import com.atlassian.bitbucket.linky.rest.cloud.BitbucketCloud.Production
import com.atlassian.bitbucket.linky.rest.pagination.Page
import java.net.URI
import java.util.concurrent.CompletableFuture

interface BitbucketCloudApi {
    fun repository(repositoryId: RepositoryId): RepositoryApi
    fun snippets(workspaceId: String? = null): SnippetsApi
    fun ownUser(): OwnUserApi
}

typealias CloudPage<T> = Page<BitbucketCloudApi, T>

interface RepositoryApi {
    fun commit(commit: String): CommitApi
    fun pipelines(): PipelinesApi
}

interface PipelinesApi {
    fun page(pageNumber: Int = 1): CompletableFuture<CloudPage<Pipeline>>
}

class BitbucketCloudApiConfig {
    var instance: BitbucketCloud = Production
    var authentication: Authentication = Guest
}

sealed class BitbucketCloud(
    val hostname: String,
    val apiHostname: String
) {
    val name: String = javaClass.simpleName
    val baseUrl: URI = hostname.toUrl()
    val apiBaseUrl: URI = apiHostname.toUrl()

    object Production : BitbucketCloud("bitbucket.org", "api.bitbucket.org")

    object Staging : BitbucketCloud("staging.bb-inf.net", "api-staging.bb-inf.net")

    // Used in tests
    internal class Custom(url: String) : BitbucketCloud(url, url)

    private fun String.toUrl() = URI.create(if (this.startsWith("http")) this else "https://$this/")
}

data class RepositoryId(val workspace: String, val slug: String)
