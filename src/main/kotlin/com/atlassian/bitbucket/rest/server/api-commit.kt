package com.atlassian.bitbucket.rest.server

import com.atlassian.bitbucket.rest.PullRequest
import java.util.concurrent.CompletableFuture

interface CommitApi {
    fun relatedPullRequests(start: Int = 0): CompletableFuture<ServerPage<PullRequest>>
}

enum class PullRequestState {
    MERGED, OPEN, DECLINED
}
