package com.atlassian.bitbucket.rest.cloud

import com.atlassian.bitbucket.rest.PullRequest
import com.atlassian.bitbucket.rest.auth.Authentication
import com.atlassian.bitbucket.rest.auth.Authentication.Guest
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud.Production
import com.atlassian.bitbucket.rest.pagination.Page
import java.net.URI
import java.util.*
import java.util.concurrent.CompletableFuture

interface BitbucketCloudApi {
    fun repository(repositoryId: RepositoryId): RepositoryApi
    fun snippets(workspaceId: String? = null): SnippetsApi
}

interface RepositoryApi {
    fun commit(commit: String): CommitApi
    fun pipelines(): PipelinesApi
}

interface CommitApi {
    fun relatedPullRequests(pageNumber: Int = 1): CompletableFuture<Page<PullRequest>>
}

interface PipelinesApi {
    fun page(pageNumber: Int = 1): CompletableFuture<Page<Pipeline>>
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
    val baseUrl: URI = URI.create("https://$hostname/")
    val apiBaseUrl: URI = URI.create("https://$apiHostname/")

    object Production : BitbucketCloud("bitbucket.org", "api.bitbucket.org")

    object Staging : BitbucketCloud("staging.bb-inf.net", "api-staging.bb-inf.net")
}

sealed class RepositoryId {
    abstract fun urlPresentation(): String

    data class WorkspaceAndSlug(val workspace: String, val slug: String) : RepositoryId() {
        override fun urlPresentation() = "$workspace/$slug"
    }

    data class Uuid(val uuid: UUID) : RepositoryId() {
        override fun urlPresentation() = "{}/{$uuid}"
    }
}

inline class Link(val href: URI)

data class Pipeline(val uuid: UUID)
