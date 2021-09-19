package com.atlassian.bitbucket.linky.rest.cloud

import com.github.kittinunf.fuel.core.FuelManager
import com.google.gson.Gson

interface RepositoryApi {
    fun commit(commit: String): CommitApi
    fun pipelines(): PipelinesApi
}

class RepositoryApiImpl(
    private val fuel: FuelManager,
    private val gson: Gson,
    private val repositoryId: RepositoryId
) : RepositoryApi {
    override fun commit(commit: String): CommitApi =
        CommitApiImpl(fuel, gson, repositoryId, commit)

    override fun pipelines(): PipelinesApi =
        PipelinesApiImpl(fuel, gson, repositoryId)
}
