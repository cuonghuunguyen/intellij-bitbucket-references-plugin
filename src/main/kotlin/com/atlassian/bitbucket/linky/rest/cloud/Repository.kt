package com.atlassian.bitbucket.linky.rest.cloud

import java.util.UUID

data class Repository(
    val uuid: UUID,
    val name: String,
    val slug: String,
    val workspace: Workspace,
) {
    fun getId() = RepositoryId.Uuids(workspace.uuid, uuid)
}

data class Workspace(
    val uuid: UUID,
    val name: String,
    val slug: String,
)
