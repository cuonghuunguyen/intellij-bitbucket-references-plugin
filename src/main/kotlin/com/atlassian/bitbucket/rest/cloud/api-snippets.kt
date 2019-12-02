package com.atlassian.bitbucket.rest.cloud

import java.io.InputStream
import java.time.Instant
import java.util.concurrent.CompletableFuture

interface SnippetsApi {
    fun create(
        files: List<SnippetFile>,
        title: String? = null,
        access: Access = Access.PRIVATE,
        scm: Scm = Scm.GIT,
        workspaceId: String? = null
    ): CompletableFuture<Snippet>
}

data class SnippetFile(val name: String, val contentProvider: () -> InputStream)

enum class Access { PRIVATE, PUBLIC }
enum class Scm { GIT, HG }

data class Snippet(
    val id: String,
    val title: String,
    val creator: User?,
    val owner: Account,
    val scm: Scm,
    val isPrivate: Boolean,
    val createdDate: Instant,
    val updatedDate: Instant,
    val files: Map<String, Links>,
    val links: Links
)
