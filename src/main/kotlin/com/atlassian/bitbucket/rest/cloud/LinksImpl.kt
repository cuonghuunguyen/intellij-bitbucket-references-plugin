package com.atlassian.bitbucket.rest.cloud

import java.net.URI

data class LinkBean(val href: String) {
    fun toLink(): Link {
        return Link(URI.create(href))
    }
}
