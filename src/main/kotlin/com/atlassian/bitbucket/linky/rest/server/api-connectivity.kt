package com.atlassian.bitbucket.linky.rest.server

import java.util.concurrent.CompletableFuture

interface ConnectivityTestApi {
    fun authenticatedResource(): CompletableFuture<Void>

    @Throws(BitbucketRedirectException::class)
    fun unauthenticatedResource(): CompletableFuture<Void>
}

class BitbucketRedirectException(val location: String) : RuntimeException()
