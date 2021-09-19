package com.atlassian.bitbucket.linky.rest.cloud

import java.util.UUID

sealed class RepositoryId {
    abstract val workspace: String
    abstract val slug: String

    data class WorkspaceAndSlug(
        override val workspace: String,
        override val slug: String,
    ) : RepositoryId()

    data class Uuids(
        val workspaceUuid: UUID,
        val repositoryUuid: UUID,
    ) : RepositoryId() {
        override val workspace: String = workspaceUuid.toBitbucketUuid()
        override val slug: String = repositoryUuid.toBitbucketUuid()
    }
}
