package com.atlassian.bitbucket.linky.rest.cloud

import com.atlassian.bitbucket.linky.rest.mapException
import com.github.kittinunf.fuel.core.BlobDataPart
import com.github.kittinunf.fuel.core.FuelManager
import com.github.kittinunf.fuel.core.Headers
import com.github.kittinunf.fuel.gson.responseObject
import com.google.gson.Gson
import java.io.InputStream
import java.net.URI
import java.util.concurrent.CompletableFuture

interface SnippetsApi {
    fun create(
        files: List<SnippetFile>,
        title: String? = null,
        access: Access = Access.PRIVATE,
    ): CompletableFuture<Snippet>
}

data class SnippetFile(val name: String, val contentProvider: () -> InputStream)

enum class Access { PRIVATE, PUBLIC }

data class Snippet(
    val id: String,
    val link: URI
)

class SnippetsApiImpl(
    private val fuel: FuelManager,
    private val gson: Gson,
    private val workspaceId: String?,
) : SnippetsApi {

    override fun create(
        files: List<SnippetFile>,
        title: String?,
        access: Access,
    ): CompletableFuture<Snippet> {
        val future = CompletableFuture<Snippet>()
        val createSnippetUrl = when (workspaceId) {
            null -> BitbucketCloud.createSnippetUrl
            else -> BitbucketCloud.createSnippetForUserUrl(workspaceId)
        }

        val parameters = mutableListOf(
            "scm" to "git",
            "is_private" to (access == Access.PRIVATE),
        )
        title?.let { parameters.add("title" to it) }

        fuel.upload(createSnippetUrl.toString(), parameters = parameters)
            .apply {
                for (file in files) {
                    add(
                        BlobDataPart(
                            file.contentProvider(),
                            "file",
                            filename = file.name
                        )
                    )
                }
            }
            .header(Headers.ACCEPT, "application/json")
            .responseObject<SnippetBean>(gson) { _, _, result ->
                result.fold(
                    success = { future.complete(it.toSnippet()) },
                    failure = { future.completeExceptionally(it.mapException("create snippet")) }
                )
            }

        return future
    }
}

private const val query = "?fields=id,links.html"

private val BitbucketCloud.createSnippetUrl: URI
    get() = apiBaseUrl.resolve("2.0/snippets$query")

private fun BitbucketCloud.createSnippetForUserUrl(accountId: String): URI =
    apiBaseUrl.resolve("2.0/snippets/$accountId$query")

private data class SnippetBean(
    val id: String,
    val links: HtmlLinksBean
) {
    fun toSnippet() = Snippet(
        id = id,
        link = links.uri()
    )
}
