package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.linky.discovery.RemoteUrl
import com.atlassian.bitbucket.linky.hosting.BitbucketServer
import com.atlassian.bitbucket.linky.hosting.baseUri
import com.atlassian.bitbucket.linky.repository.isGit
import com.atlassian.bitbucket.linky.repository.isHg
import com.intellij.dvcs.repo.Repository
import okhttp3.HttpUrl

sealed class BitbucketRepository(val repository: Repository,
                                 val remoteUrl: RemoteUrl,
                                 val slug: String) {
    abstract val baseUri: HttpUrl

    abstract val fullSlug: String

    class Cloud(repository: Repository,
                remoteUrl: RemoteUrl,
                val hosting: BitbucketCloudInstance,
                val owner: String,
                slug: String) : BitbucketRepository(repository, remoteUrl, slug) {
        override val baseUri: HttpUrl
            get() = HttpUrl.get(hosting.baseUri)?.newBuilder()
                    ?.addPathSegment(owner)
                    ?.addPathSegment(slug)
                    ?.build() ?: throw IllegalArgumentException("Malformed Cloud hosting URL '${hosting.baseUri}'")
        override val fullSlug: String
            get() = "$owner/$slug"

        override fun toString(): String {
            return "BitbucketCloudRepository{$fullSlug}"
        }
    }

    class Server(repository: Repository,
                 remoteUrl: RemoteUrl,
                 val hosting: BitbucketServer,
                 val projectKey: String,
                 slug: String) : BitbucketRepository(repository, remoteUrl, slug) {
        override val baseUri: HttpUrl
            get() = HttpUrl.get(hosting.baseUri)?.newBuilder()
                    ?.addPathSegment("projects")
                    ?.addPathSegment(projectKey)
                    ?.addPathSegment("repos")
                    ?.addPathSegment(slug)
                    ?.build() ?: throw IllegalArgumentException("Malformed Server hosting URL '${hosting.baseUri}'")
        override val fullSlug: String
            get() = "$projectKey/$slug"

        override fun toString(): String {
            return "BitbucketServerRepository{$fullSlug}"
        }
    }

    fun isGit() = repository.isGit()
    fun isHg() = repository.isHg()
}
