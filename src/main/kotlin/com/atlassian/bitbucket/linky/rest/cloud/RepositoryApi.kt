package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.mapException
import com.github.kittinunf.fuel.core.FuelManager
import com.github.kittinunf.fuel.gson.responseObject
import com.google.gson.Gson
import org.apache.http.client.utils.URIBuilder
import java.util.UUID
import java.util.concurrent.CompletableFuture

interface RepositoryApi {
    fun fetch(): CompletableFuture<Repository>
    fun commit(commit: String): CommitApi
    fun pipelines(): PipelinesApi
    fun pipeline(pipelineUuid: UUID): PipelineApi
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

    override fun pipeline(pipelineUuid: UUID): PipelineApi =
        PipelineApiImpl(fuel, gson, repositoryId, pipelineUuid)

    override fun fetch(): CompletableFuture<Repository> {
        val future = CompletableFuture<Repository>()
        fuel.get(
            URIBuilder(BitbucketCloud.apiBaseUrl)
                .setPathSegments("2.0", "repositories", repositoryId.workspace, repositoryId.slug)
                .build().toString(),
            listOf(
                "fields" to "uuid,name,slug,workspace.uuid,workspace.name,workspace.slug",
            )
        ).responseObject<RepositoryBean>(gson) { _, _, result ->
            result.fold(
                success = { future.complete(it.toRepository()) },
                failure = { future.completeExceptionally(it.mapException("repository")) },
            )
        }

        return future
    }
}

private class RepositoryBean(
    val uuid: String,
    val name: String,
    val slug: String,
    val workspace: WorkspaceBean,
) {
    fun toRepository() = Repository(
        parseBitbucketUuid(uuid),
        name,
        slug,
        workspace.toWorkspace(),
    )
}

private class WorkspaceBean(
    val uuid: String,
    val name: String,
    val slug: String,
) {
    fun toWorkspace() = Workspace(
        parseBitbucketUuid(uuid),
        name,
        slug,
    )
}
