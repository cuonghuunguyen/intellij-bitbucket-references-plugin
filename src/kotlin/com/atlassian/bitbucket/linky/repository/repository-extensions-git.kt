package com.atlassian.bitbucket.linky.repository

import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.UriScheme
import com.atlassian.bitbucket.linky.discovery.RemoteUrl
import com.atlassian.bitbucket.linky.logger
import com.intellij.openapi.components.service
import git4idea.GitUtil
import git4idea.repo.GitRemote
import git4idea.repo.GitRepository

private val log = logger()
private val remoteUrlParser = GitRemoteUrlParser()

fun GitRepository.getCurrentRemoteUrl(): RemoteUrl? =
        getMainRemote()?.pushUrls?.first()?.let { remoteUrlParser.parseRemoteUrl(it) }

fun GitRepository.getRemoteUrls(): List<RemoteUrl> =
        remotes.flatMap { it.pushUrls }
                .distinct()
                .map { remoteUrlParser.parseRemoteUrl(it) }
                .filterNotNull()

fun GitRepository.hasRevisionBeenPushed(revision: Revision) =
        project.service<GitRevisionPushStatusReporter>().hasRevisionBeenPushed(this, revision)

private fun GitRepository.getMainRemote(): GitRemote? {
    val trackInfo = GitUtil.getTrackInfoForCurrentBranch(this)
    if (trackInfo != null) {
        return trackInfo.remote
    }

    val defaultRemote = GitUtil.getDefaultRemote(remotes)
    if (defaultRemote != null) {
        return defaultRemote
    }

    return null
}

private class GitRemoteUrlParser {
    fun parseRemoteUrl(url: String): RemoteUrl? {
        var urlToParse = url.toLowerCase()
        if (!urlToParse.contains("://")) {
            urlToParse = "ssh://$urlToParse"
        }
        try {
            return parseRemoteCoordinates(java.net.URI(urlToParse))
        } catch(e: java.net.URISyntaxException) {
            log.warn("Failed to parse URI '$url' -> '$urlToParse'")
            return null
        }
    }

    private fun parseRemoteCoordinates(uri: java.net.URI): RemoteUrl? {
        val scheme = UriScheme.forName(uri.scheme)

        if (scheme == null) {
            log.warn("Unknown scheme '${uri.scheme}' in the URI '$uri'")
            return null
        }

        var host = uri.host
        val port = uri.port
        val authority = uri.authority
        var path = uri.path?.removeSuffix(".git") ?: ""

        // host might be null for Bitbucket Cloud SSH URLs
        if (host == null && authority != null) {
            val colonIndex = authority.lastIndexOf(':')
            if (colonIndex > 0) {
                host = authority.substring(authority.indexOf('@') + 1, colonIndex)
                path = authority.substring(colonIndex + 1) + path
            }
        }

        path = path.removeSuffix("/")
        if (!path.startsWith("/")) {
            path = "/$path"
        }

        if (host == null) {
            log.debug("No hostname parsed from the URI '$uri'")
            return null
        }

        return RemoteUrl(scheme, host, port, path)
    }
}
