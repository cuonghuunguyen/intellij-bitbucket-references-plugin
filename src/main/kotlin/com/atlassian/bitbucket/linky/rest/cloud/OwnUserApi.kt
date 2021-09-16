package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.mapException
import com.github.kittinunf.fuel.core.FuelManager
import com.github.kittinunf.fuel.gson.responseObject
import com.google.gson.Gson
import org.apache.http.client.utils.URIBuilder
import java.util.concurrent.CompletableFuture

interface OwnUserApi {
    fun getUser(): CompletableFuture<User>
}

class DefaultOwnUserApi(
    private val fuel: FuelManager,
    private val gson: Gson,
    private val instance: BitbucketCloud,
) : OwnUserApi {
    override fun getUser(): CompletableFuture<User> {
        val future = CompletableFuture<User>()
        val userUrl = URIBuilder(instance.apiBaseUrl).setPathSegments("2.0", "user").build()

        fuel.get(userUrl.toString())
            .responseObject<UserBean>(gson) { _, _, result ->
                result.fold(
                    success = { future.complete(it.toUser()) },
                    failure = { future.completeExceptionally(it.mapException("own user")) }
                )
            }
        return future
    }
}
