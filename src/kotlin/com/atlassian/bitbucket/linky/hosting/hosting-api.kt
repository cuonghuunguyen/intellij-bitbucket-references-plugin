@file:JvmName("HostingUtils")

package com.atlassian.bitbucket.linky.hosting

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.Production
import com.atlassian.bitbucket.cloud.rest.Staging
import com.atlassian.bitbucket.linky.UriScheme
import java.net.URI
import java.util.*

val BitbucketCloudInstance.baseUri
    get() = baseUrl.uri()

val BitbucketCloudInstance.id
    get() = when (this) {
        is Production -> UUID(0, 1)
        is Staging -> UUID(0, 2)
        else -> UUID.nameUUIDFromBytes(baseUrl.toString().toByteArray())
    }

val BitbucketCloudInstance.name
    get() = when (this) {
        is Production -> "Production"
        is Staging -> "Staging"
        else -> "Custom"
    }

interface BitbucketCloudRegistry {
    fun add(scheme: UriScheme, hostname: String, port: Int, cloud: BitbucketCloudInstance)
    fun lookup(scheme: UriScheme, hostname: String, port: Int): BitbucketCloudInstance?
    fun isStagingDiscovered(): Boolean
}

data class BitbucketServer(val id: UUID, val baseUri: URI)

interface BitbucketServerRegistry {
    fun add(scheme: UriScheme, hostname: String, port: Int, path: String, uri: URI): BitbucketServer
    fun lookup(scheme: UriScheme, hostname: String, port: Int, path: String): BitbucketServer?
}
