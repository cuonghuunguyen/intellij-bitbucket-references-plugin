package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.linky.BitbucketRepository
import com.atlassian.bitbucket.linky.Revision
import java.lang.IllegalStateException
import java.lang.UnsupportedOperationException

suspend fun fetchRelatedPullRequests(repository: BitbucketRepository.Server, revision: Revision): List<RelatedPullRequest> {
//    TODO("Not here yet")
    throw UnsupportedOperationException()
}
