package com.atlassian.bitbucket.rest.cloud

import java.net.URI

typealias Links = Map<String, Link>

data class Link(val href: URI)

sealed class Account(
    val id: String,
    open val links: Links
)

data class User(
    val name: String,
    val nickname: String,
    val accountId: String,
    override val links: Links
) : Account(accountId, links)

data class Team(
    val name: String,
    val username: String,
    override val links: Links
) : Account(username, links)
