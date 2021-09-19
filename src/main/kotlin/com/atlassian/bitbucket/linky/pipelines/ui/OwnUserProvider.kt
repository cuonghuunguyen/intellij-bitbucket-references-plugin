package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.cloud.User
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import java.util.concurrent.CompletableFuture

@Service
class OwnUserProvider(private val project: Project) {
    private var user: User? = null

    fun getOwnUser(
        authenticatedActionDescription: String,
    ): CompletableFuture<User> {
        val future = CompletableFuture<User>()
        val currentUser = user
        if (currentUser != null) {
            future.complete(currentUser)
        } else {
            project.service<BitbucketRestClientProvider>()
                .bitbucketCloudRestClient(authenticatedActionDescription)
                .thenCompose { it?.ownUser()?.fetchUser() }
                .thenAccept { fetchedUser ->
                    user = fetchedUser
                    future.complete(fetchedUser)
                }
        }

        return future
    }
}
