@file:JvmName("HostingUtils")

package com.atlassian.bitbucket.linky.hosting

import com.atlassian.bitbucket.linky.UriScheme
import com.intellij.credentialStore.Credentials
import okhttp3.HttpUrl
import java.net.URI
import java.util.*

interface Hosting {
    val id: UUID
    val baseUri: URI
}

interface HostingRegistry<T : Hosting> {
    fun get(id: UUID): T?
    fun get(baseUri: URI): T?
    fun list(): List<T>
    fun remove(hosting: T)
}

data class BitbucketCloud(override val id: UUID, override val baseUri: URI) : Hosting

interface BitbucketCloudRegistry : HostingRegistry<BitbucketCloud> {
    fun getOrAdd(scheme: UriScheme, hostname: String, port: Int, uri: URI): BitbucketCloud
    fun lookup(scheme: UriScheme, hostname: String, port: Int): BitbucketCloud?
}

data class BitbucketServer(override val id: UUID, override val baseUri: URI) : Hosting

interface BitbucketServerRegistry : HostingRegistry<BitbucketServer> {
    fun getOrAdd(scheme: UriScheme, hostname: String, port: Int, path: String, uri: URI): BitbucketServer
    fun lookup(scheme: UriScheme, hostname: String, port: Int, path: String): BitbucketServer?
}

interface HostingCredentialsRegistry {
    fun getCredentials(hosting: Hosting): Credentials?
    fun setCredentials(hosting: Hosting, credentials: Credentials)
    fun removeCredentials(hosting: Hosting)
}

fun createBitbucketCloud(id: UUID, baseUri: URI): BitbucketCloud = BitbucketCloud(id, baseUri)

fun createBitbucketServer(id: UUID, baseUri: URI): BitbucketServer = BitbucketServer(id, baseUri)
