package com.atlassian.bitbucket.linky.pullrequest

import com.atlassian.bitbucket.linky.BitbucketRepository
import com.atlassian.bitbucket.server.rest.BitbucketServerApi
import com.atlassian.bitbucket.server.rest.PullRequest
import com.atlassian.bitbucket.server.rest.PullRequestState

/**
 * Provides pull requests currently only from Bitbucket Server.
 */
interface PullRequestService {

    /**
     * Returns a list of Pull Requests in the provided [BitbucketRepository] which have not been merged yet.
     */
    fun getOpenPullRequests(repository: BitbucketRepository): List<PullRequest>

    /**
     * Returns the Pull Request the IDE is currently showing, `null` otherwise.
     */
    fun getReviewedPullRequest(): PullRequest?

    /**
     * Registers the currently shown Pull Request.
     */
    fun reviewPullRequest(pullRequest: PullRequest)

    /**
     * Unregisters currently shown Pull Request.
     */
    fun stopReviewingPullRequest()
}

class DefaultPullRequestService(private var activePullRequest: PullRequest? = null) : PullRequestService {

    private fun getServerPullRequests(repository: BitbucketRepository.Server): List<PullRequest> =
            BitbucketServerApi
                    .authenticated(repository.baseUri.toString(), "username", "password")
                    .repository(repository.projectKey, repository.slug)
                    .pullRequests()
                    .withState(PullRequestState.OPEN)
                    .list()
                    .toList()
                    .toBlocking()
                    .single()

    override fun getReviewedPullRequest(): PullRequest? = activePullRequest

    override fun reviewPullRequest(pullRequest: PullRequest) {
        activePullRequest = pullRequest
    }

    override fun stopReviewingPullRequest() {
        activePullRequest = null
    }

    override fun getOpenPullRequests(repository: BitbucketRepository): List<PullRequest> =
            when (repository) {
                is BitbucketRepository.Server -> getServerPullRequests(repository)
                else -> emptyList()
            }
}
