package com.atlassian.bitbucket.linky.rest.cloud

import java.net.URI

const val BBC_MOCK_URL = "BitbucketLinky-BitbucketCloud-URL"

object BitbucketCloud {
    val baseUrl: URI by lazy {
        URI.create(System.getProperty(BBC_MOCK_URL) ?: "https://bitbucket.org/")
    }
    val apiBaseUrl: URI by lazy {
        URI.create(System.getProperty(BBC_MOCK_URL) ?: "https://api.bitbucket.org/")
    }

    // Kept for backward dependency, used to store state
    const val name = "Production"
}
