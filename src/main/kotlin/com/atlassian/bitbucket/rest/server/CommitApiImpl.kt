package com.atlassian.bitbucket.rest.server

import com.atlassian.bitbucket.rest.PullRequest
import com.atlassian.bitbucket.rest.pagination.Page
import com.github.kittinunf.fuel.core.FuelManager
import com.google.gson.Gson
import java.util.concurrent.CompletableFuture

class CommitApiImpl(
    private val fuel: FuelManager,
    private val gson: Gson,
    private val instance: BitbucketServer,
    private val repositoryId: RepositoryId,
    private val commit: String
) : CommitApi {

    override fun relatedPullRequests(pageNumber: Int): CompletableFuture<Page<PullRequest>> {
        TODO("not implemented") //To change body of created functions use File | Settings | File Templates.
    }
}
