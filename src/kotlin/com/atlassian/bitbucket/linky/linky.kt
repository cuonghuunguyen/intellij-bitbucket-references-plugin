package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.linky.actions.LinkyFile
import com.atlassian.bitbucket.linky.actions.Revision
import com.atlassian.bitbucket.linky.blame.BlameLineReferenceProvider
import com.atlassian.bitbucket.linky.repository.BitbucketRepositorySettings
import com.atlassian.bitbucket.linky.repository.SettingKey
import com.atlassian.bitbucket.linky.util.LineSelections.collectLinesSelections
import com.intellij.dvcs.repo.Repository
import java.net.URI
import java.util.*

interface BitbucketLinky {
    /**
     * @return base [URI] of the repository
     */
    fun getBaseUri(): URI

    /**
     * Builds a [URI] to the commit view with the requested line in the file selected.
     * The file that appears in the commit is the ancestor of the requested file,
     * and the selected line historically corresponds to the requested line.
     */
    fun getCommitViewUri(commitReference: Revision, linkyFile: LinkyFile, lineNumber: Int): URI

    /**
     * @return [URI] to the source view of current branch/commit of the repository
     */
    fun getSourceViewUri(): URI

    /**
     * @return [URI] to the source view with selected lines of specified revision of the provided file
     */
    fun getSourceViewUri(linkyFile: LinkyFile, commitReference: Revision, linesSelections: List<LinesSelection>): URI

    /**
     * Builds URI for pull request for currently selected branch
     *
     * @return {@link Optional} with [URI] to pull request creation page if current branch name is known,
     * {@link Optional#empty()} otherwise
     */
    fun getPullRequestUri(): Optional<URI>
}

// TODO BlameLineReferenceProvider might be returned from Repository which we already have: less fields to store

class CloudLinky(private val cloud: BitbucketRepository.Cloud,
                 private val settings: BitbucketRepositorySettings,
                 private val blameLineReferenceProvider: BlameLineReferenceProvider) : BitbucketLinky {
    private val sourceViewRelativePath = "src"

    override fun getBaseUri(): URI = cloud.baseUri.uri()

    override fun getCommitViewUri(commitReference: Revision, linkyFile: LinkyFile, lineNumber: Int): URI =
            cloud.baseUri.newBuilder()
                    .addPathSegment("commits")
                    .addPathSegment(commitReference)
                    .let { urlBuilder ->
                        blameLineReferenceProvider.getBlameLineReference(linkyFile.virtualFile, lineNumber)
                                .map { urlBuilder.fragment("L${it.first}T${it.second}") }
                                .orElse(urlBuilder)
                    }.build().uri()

    override fun getSourceViewUri(): URI = cloud.baseUri.newBuilder().addPathSegment(sourceViewRelativePath).build().uri()

    override fun getSourceViewUri(linkyFile: LinkyFile,
                                  commitReference: Revision,
                                  linesSelections: List<LinesSelection>): URI {
        val urlBuilder = cloud.baseUri.newBuilder()
                .addPathSegment(sourceViewRelativePath)
                .addPathSegment(commitReference)
                .addPathSegments(linkyFile.relativePath)

        val fragment = collectLinesSelections(linesSelections, linkyFile.name + "-", ",", ":", "")
        fragment.ifPresent { urlBuilder.fragment(it) }

        return urlBuilder.build().uri()
    }

    override fun getPullRequestUri(): Optional<URI> =
            cloud.repository.currentBranchName.let {
                Optional.ofNullable(it)
                        .map {
                            cloud.baseUri.newBuilder()
                                    .addPathSegment("pull-requests")
                                    .addPathSegment("new")
                                    .addQueryParameter("source", it)
                                    .apply {
                                        settings.getProperty(cloud, SettingKey.PULL_REQUEST_DEFAULT_TARGET_BRANCH_NAME)?.let {
                                            addQueryParameter("dest", it)
                                        }
                                    }
                                    .build().uri()
                        }
            }
}

class ServerLinky(private val server: BitbucketRepository.Server,
                  private val settings: BitbucketRepositorySettings,
                  private val blameLineReferenceProvider: BlameLineReferenceProvider) : BitbucketLinky {
    private val sourceViewRelativePath = "browse"

    override fun getBaseUri(): URI = server.baseUri.uri()

    override fun getCommitViewUri(commitReference: Revision, linkyFile: LinkyFile, lineNumber: Int): URI =
            server.baseUri.newBuilder()
                    .addPathSegment("commits")
                    .addPathSegment(commitReference)
                    .let { urlBuilder ->
                        blameLineReferenceProvider.getBlameLineReference(linkyFile.virtualFile, lineNumber)
                                // Bitbucket Server doesn't support line selection in the commit view
                                .map { urlBuilder.fragment(it.first) }
                                .orElse(urlBuilder)
                    }.build().uri()

    override fun getSourceViewUri(): URI = server.baseUri.newBuilder().addPathSegment(sourceViewRelativePath).build().uri()

    override fun getSourceViewUri(linkyFile: LinkyFile,
                                  commitReference: Revision,
                                  linesSelections: List<LinesSelection>): URI {
        val urlBuilder = server.baseUri.newBuilder()
                .addPathSegment(sourceViewRelativePath)
                .addPathSegments(linkyFile.relativePath)
                .addQueryParameter("at", commitReference)

        val fragment = collectLinesSelections(linesSelections, "", ",", "-", "")
        fragment.ifPresent { urlBuilder.fragment(it) }

        return urlBuilder.build().uri()
    }

    override fun getPullRequestUri(): Optional<URI> {
        val branchName = server.repository.currentBranchName
        return Optional.ofNullable(branchName)
                .map {
                    server.baseUri.newBuilder()
                            .addPathSegments("pull-requests")
                            .query("create")
                            .addQueryParameter("sourceBranch", it)
                            .apply {
                                settings.getProperty(server, SettingKey.PULL_REQUEST_DEFAULT_TARGET_BRANCH_NAME)?.let {
                                    addQueryParameter("targetBranch", it)
                                }
                            }
                            .build().uri()
                }
    }
}

fun Repository.currentVcsReference() = currentRevision ?: currentBranchName ?: ""
