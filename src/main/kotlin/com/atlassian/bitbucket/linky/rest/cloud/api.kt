package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.auth.Authentication
import com.atlassian.bitbucket.linky.rest.auth.Authentication.Guest
import com.atlassian.bitbucket.linky.rest.pagination.Page
import java.net.URI
import java.util.concurrent.CompletableFuture

interface BitbucketCloudApi {
    fun repository(repositoryId: RepositoryId): RepositoryApi
    fun snippets(workspaceId: String? = null): SnippetsApi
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
    var authentication: Authentication = Guest
}

private const val PROPERTY_PREFIX = "BitbucketLinky-BitbucketCloud"
const val HOSTNAME_PROPERTY = "$PROPERTY_PREFIX-hostname"
const val API_HOSTNAME_PROPERTY = "$PROPERTY_PREFIX-api-hostname"

object BitbucketCloud {
    val baseUrl: URI by lazy {
        URI.create(System.getProperty(HOSTNAME_PROPERTY) ?: "https://bitbucket.org/")
    }
    val apiBaseUrl: URI by lazy {
        URI.create(System.getProperty(API_HOSTNAME_PROPERTY) ?: "https://api.bitbucket.org/")
    }
    // Kept for backward dependency, used to store state
    const val name = "Production"
}

data class RepositoryId(val workspace: String, val slug: String)
