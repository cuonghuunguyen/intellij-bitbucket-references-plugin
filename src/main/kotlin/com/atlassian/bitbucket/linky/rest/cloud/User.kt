package com.atlassian.bitbucket.linky.rest.cloud

import java.net.URI
import java.util.UUID

data class User(
    val uuid: UUID,
    val name: String,
    val avatarUrl: URI,
)

internal class UserBean(
    val uuid: String,
    val displayName: String,
    val links: AvatarLinksBean,
) {
    fun toUser(): User = User(parseBitbucketUuid(uuid), displayName, links.uri())
}
