package com.atlassian.bitbucket.linky.discovery

import com.atlassian.bitbucket.linky.hosting.BitbucketCloudRegistry
import com.atlassian.bitbucket.linky.hosting.BitbucketServerRegistry
import com.atlassian.bitbucket.rest.cloud.BitbucketCloud
import com.atlassian.bitbucket.rest.server.BitbucketServer

interface ManualRepositoryLinker {
    fun register(remoteUrl: RemoteUrl, cloud: BitbucketCloud)
    fun register(remoteUrl: RemoteUrl, server: BitbucketServer)
}

class DefaultManualRepositoryLinker(
    private val cloudRegistry: BitbucketCloudRegistry,
    private val serverRegistry: BitbucketServerRegistry
) : ManualRepositoryLinker {
    override fun register(remoteUrl: RemoteUrl, cloud: BitbucketCloud) {
        if (remoteUrl.matchesCloudPattern()) {
            cloudRegistry.add(remoteUrl.scheme, remoteUrl.hostname, remoteUrl.port, cloud)
        } else {
            throw IllegalArgumentException("Remote URL path '${remoteUrl.path}' doesn't match Bitbucket Cloud pattern")
        }
    }

    override fun register(remoteUrl: RemoteUrl, server: BitbucketServer) {
        if (remoteUrl.matchesServerPattern()) {
            val (appPath, _, _) = remoteUrl.serverPathProjectAndSlug()
            serverRegistry.add(remoteUrl.scheme, remoteUrl.hostname, remoteUrl.port, appPath, server)
        } else {
            throw IllegalArgumentException("Remote URL path '${remoteUrl.path}' doesn't match Bitbucket Server pattern")
        }
    }
}
