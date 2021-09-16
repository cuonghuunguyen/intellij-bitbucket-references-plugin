package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.cloud.BitbucketCloud
import com.atlassian.bitbucket.linky.rest.cloud.User
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import java.util.concurrent.CompletableFuture

@Service
class OwnUserProvider(private val project: Project) {
    private val users = mutableMapOf<BitbucketCloud, User>()

    fun getOwnUser(
        authenticatedActionDescription: String,
        cloud: BitbucketCloud = BitbucketCloud.Production,
    ): CompletableFuture<User> {
        val future = CompletableFuture<User>()
        val user = users[cloud]
        if (user != null) {
            future.complete(user)
        } else {
            project.service<BitbucketRestClientProvider>()
                .bitbucketCloudRestClient(cloud, authenticatedActionDescription)
                .thenCompose { it?.ownUser()?.getUser() }
                .thenAccept { fetchedUser ->
                    users[cloud] = fetchedUser
                    future.complete(fetchedUser)
                }
        }

        return future
    }
}
