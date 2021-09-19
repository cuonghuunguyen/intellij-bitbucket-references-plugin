package com.atlassian.bitbucket.linky.rest.cloud

import java.util.UUID

sealed class RepositoryId(
    open val workspace: String,
    open val slug: String,
) {
    data class WorkspaceAndSlug(
        override val workspace: String,
        override val slug: String,
    ) : RepositoryId(workspace, slug)

    data class Uuids(
        val workspaceUuid: UUID,
        val repositoryUuid: UUID,
    ) : RepositoryId(workspaceUuid.toBitbucketUuid(), repositoryUuid.toBitbucketUuid())
}
