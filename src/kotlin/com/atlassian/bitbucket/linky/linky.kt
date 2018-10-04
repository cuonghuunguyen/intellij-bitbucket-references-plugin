package com.atlassian.bitbucket.linky

import com.atlassian.bitbucket.linky.repository.RepositorySettings
import com.atlassian.bitbucket.linky.repository.SettingKey
import com.atlassian.bitbucket.linky.util.LineSelections.collectLinesSelections
import java.net.URI
import java.util.*

typealias Revision = String

fun Revision.short() = this.substring(0, Math.min(length, 8))

interface BitbucketLinky {
    /**
     * @return base [URI] of the repository
     */
    fun getBaseUri(): URI

    /**
     * Builds a [URI] to the requested commit view.
     */
    fun getCommitViewUri(commitReference: Revision): URI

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
     * @return [URI] to the source view with selected lines of the specific file
     */
    fun getSourceViewUri(linkyFile: LinkyFile, linesSelections: List<LinesSelection>): URI

    /**
     * Builds URI for pull request for currently selected branch
     *
     * @return {@link Optional} with [URI] to pull request creation page if current branch name is known,
     * {@link Optional#empty()} otherwise
     */
    fun getPullRequestUri(): Optional<URI>
}

class CloudLinky(private val cloud: BitbucketRepository.Cloud,
                 private val settings: RepositorySettings) : BitbucketLinky {
    private val sourceViewRelativePath = "src"

    override fun getBaseUri(): URI = cloud.baseUri.uri()

    override fun getCommitViewUri(commitReference: Revision): URI =
            cloud.baseUri.newBuilder()
                    .addPathSegment("commits")
                    .addPathSegment(commitReference)
                    .build().uri()

    override fun getCommitViewUri(commitReference: Revision, linkyFile: LinkyFile, lineNumber: Int): URI =
            cloud.baseUri.newBuilder()
                    .addPathSegment("commits")
                    .addPathSegment(commitReference)
                    .let { urlBuilder ->
                        linkyFile.blameLine(lineNumber)
                                ?.let { (file, line) -> urlBuilder.fragment("L${file}T$line") }
                                ?: urlBuilder
                    }.build().uri()

    override fun getSourceViewUri(): URI = cloud.baseUri.newBuilder().addPathSegment(sourceViewRelativePath).build().uri()

    override fun getSourceViewUri(linkyFile: LinkyFile,
                                  linesSelections: List<LinesSelection>): URI {
        val urlBuilder = cloud.baseUri.newBuilder()
                .addPathSegment(sourceViewRelativePath)
                .addPathSegment(linkyFile.revision)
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
                                        settings.getProperty(cloud.repository, SettingKey.PULL_REQUEST_DEFAULT_TARGET_BRANCH_NAME)?.let {
                                            addQueryParameter("dest", it)
                                        }
                                    }
                                    .build().uri()
                        }
            }
}

class ServerLinky(private val server: BitbucketRepository.Server,
                  private val settings: RepositorySettings) : BitbucketLinky {
    private val sourceViewRelativePath = "browse"

    override fun getBaseUri(): URI = server.baseUri.uri()

    override fun getCommitViewUri(commitReference: Revision): URI =
            server.baseUri.newBuilder()
                    .addPathSegment("commits")
                    .addPathSegment(commitReference)
                    .build().uri()

    override fun getCommitViewUri(commitReference: Revision, linkyFile: LinkyFile, lineNumber: Int): URI =
            server.baseUri.newBuilder()
                    .addPathSegment("commits")
                    .addPathSegment(commitReference)
                    .let { urlBuilder ->
                        linkyFile.blameLine(lineNumber)
                                // Bitbucket Server doesn't support line selection in the commit view, so just jump on the file
                                ?.let { (file, _) -> urlBuilder.fragment(file) }
                                ?: urlBuilder
                    }.build().uri()

    override fun getSourceViewUri(): URI = server.baseUri.newBuilder().addPathSegment(sourceViewRelativePath).build().uri()

    override fun getSourceViewUri(linkyFile: LinkyFile,
                                  linesSelections: List<LinesSelection>): URI {
        val urlBuilder = server.baseUri.newBuilder()
                .addPathSegment(sourceViewRelativePath)
                .addPathSegments(linkyFile.relativePath)
                .addQueryParameter("at", linkyFile.revision)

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
                                settings.getProperty(server.repository, SettingKey.PULL_REQUEST_DEFAULT_TARGET_BRANCH_NAME)?.let {
                                    addQueryParameter("targetBranch", it)
                                }
                            }
                            .build().uri()
                }
    }
}
