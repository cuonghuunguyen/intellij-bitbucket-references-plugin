package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.cloud.rest.BitbucketCloud
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudRestClientException
import com.atlassian.bitbucket.cloud.rest.CommitHash
import com.atlassian.bitbucket.cloud.rest.commit.PullRequestLinksIndexingException
import com.atlassian.bitbucket.cloud.rest.commit.PullRequestLinksNotEnabledException
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthNotConfiguredException
import com.atlassian.bitbucket.cloud.rest.pagination.CloudPage
import com.atlassian.bitbucket.cloud.rest.pullrequest.PullRequest
import com.atlassian.bitbucket.linky.BitbucketRepository
import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.actions.LinkyCommitActionContext
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.authenticated.CloudAuthenticator
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.atlassian.bitbucket.linky.coroutines.Background
import com.atlassian.bitbucket.linky.coroutines.UI
import com.atlassian.bitbucket.linky.gutter.DefaultGutterCommitDataProvider
import com.atlassian.bitbucket.linky.gutter.GutterCommitDataProvider
import com.atlassian.bitbucket.linky.hosting.baseUri
import com.atlassian.bitbucket.linky.icons.BitbucketLinkyIcons.Actions.PullRequestFind
import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.repository.hasRevisionBeenPushed
import com.atlassian.bitbucket.linky.stats.UsageStatistics
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.annotate.AnnotationGutterActionProvider
import com.intellij.openapi.vcs.annotate.FileAnnotation
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowId
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.content.Content
import com.intellij.ui.content.ContentFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.coroutines.CoroutineContext

private val log = logger()

open class FindCommitRelatedPullRequestsAction : CoroutineScope, DumbAwareAction(
        "Find related Pull Requests", "Find Pull Requests that reviewed the selected commit", PullRequestFind) {

    override val coroutineContext: CoroutineContext get() = Background

    override fun update(event: AnActionEvent) {
        val repositoryRevision = getBitbucketRepositoryRevision(event)
        if (repositoryRevision == null) {
            event.presentation.isEnabledAndVisible = false
        } else {
            val (bbRepo, revision) = repositoryRevision
            event.presentation.isEnabledAndVisible =
                    bbRepo is BitbucketRepository.Cloud &&
                    bbRepo.repository.hasRevisionBeenPushed(revision)
        }
    }

    override fun actionPerformed(event: AnActionEvent) {
        val (bitbucketRepository, revision) = getBitbucketRepositoryRevision(event) ?: return
        if (bitbucketRepository is BitbucketRepository.Cloud) {
            showPullRequestsForCommit(bitbucketRepository, revision)
            service<UsageStatistics>().event("FindRelatedPullRequests", event.place)
        }
    }

    internal open fun getBitbucketRepositoryRevision(event: AnActionEvent): Pair<BitbucketRepository, Revision>? {
        val ctx = event.linkyActionContext()
        val bitbucketRepository = ctx.getBitbucketRepository() ?: return null
        return when (ctx) {
            is LinkyCommitActionContext -> Pair(bitbucketRepository, ctx.revision)
            is LinkyFileActionContext -> Pair(bitbucketRepository, ctx.linkyFile.revision)
            else -> null
        }
    }

    @UseExperimental(ExperimentalCoroutinesApi::class)
    private fun showPullRequestsForCommit(cloudRepository: BitbucketRepository.Cloud, revision: Revision) = launch(UI) {
        with(cloudRepository) {
            val project = repository.project
            val cloud = hosting

            val cloudAuthHelper = project.service<CloudAuthenticator>()
            cloudAuthHelper(cloud, "list related pull requests") { restClient ->
                val prPanel = showRelatedPullRequestsToolWindow(project, revision)
                launch(Background) {
                    try {
                        val prList = fetchAllRelatedPullRequests(restClient, owner, slug, revision)
                        launch(UI) { prPanel.showPullRequests(prList.sortedBy { it.id }) }
                    } catch (e: BitbucketCloudRestClientException) {
                        showError(cloudRepository, prPanel, revision, e)
                    }
                }
            }
        }
    }

    private suspend fun fetchAllRelatedPullRequests(client: BitbucketCloudApi,
                                                    owner: String,
                                                    slug: String,
                                                    commit: CommitHash): List<PullRequest> = coroutineScope {
        fetchAll(
                client,
                client.repository(owner, slug).commit(commit).pagePullRequests(),
                mutableListOf())
    }

    private tailrec suspend fun fetchAll(client: BitbucketCloudApi,
                                         page: CloudPage<PullRequest>?,
                                         pullRequests: MutableList<PullRequest>): MutableList<PullRequest> =
            when (page) {
                null -> pullRequests
                else -> fetchAll(client, client.nextPage(page), pullRequests.apply { addAll(page.items) })
            }

    private fun showRelatedPullRequestsToolWindow(project: Project, revision: Revision): CommitPullRequestsPanel {
        val vcsToolWindow = ToolWindowManager.getInstance(project).getToolWindow(ToolWindowId.VCS)
        val (commitPullRequestsPanel, content) = vcsToolWindow.getOrCreatePullRequestsPanel(revision)

        launch(UI) {
            commitPullRequestsPanel.showLoading()
            vcsToolWindow.contentManager.setSelectedContent(content, true)
            if (vcsToolWindow.isActive.not()) {
                vcsToolWindow.activate(null)
            }
        }

        return commitPullRequestsPanel
    }

    private fun ToolWindow.getOrCreatePullRequestsPanel(revision: Revision): Pair<CommitPullRequestsPanel, Content> {
        val revisionDisplayName = revision.substring(0, minOf(revision.length, 7))
        val tabTitle = "Pull Requests: $revisionDisplayName"

        val existingContent = contentManager.contents.firstOrNull { it.displayName == tabTitle }
        return if (existingContent != null) {
            existingContent.component as CommitPullRequestsPanel to existingContent
        } else {
            val commitPullRequestsPanel = CommitPullRequestsPanel(contentManager)
            val content = ContentFactory.SERVICE.getInstance()
                    .createContent(commitPullRequestsPanel, tabTitle, true)
            launch(UI) { contentManager.addContent(content) }
            commitPullRequestsPanel to content
        }
    }

    private fun <E : BitbucketCloudRestClientException> showError(repository: BitbucketRepository.Cloud,
                                                                  prPanel: CommitPullRequestsPanel,
                                                                  revision: Revision,
                                                                  error: E) {
        // TODO timeout
        launch(UI) {
            when (error) {
                is PullRequestLinksIndexingException -> prPanel.showPullRequestsAreBeingIndexed()
                is PullRequestLinksNotEnabledException -> prPanel.showPullRequestsNeedToBeIndexed(repository, revision)
                is OAuthNotConfiguredException -> {
                    prPanel.showAuthenticationRequiredError()
                    throw error
                }
                is IOException -> {
                    log.warn("Failed to fetch related Pull Requests for $repository", error)
                    prPanel.showNetworkError()
                }
                else -> {
                    log.error("Failed to fetch related Pull Requests for $repository", error)
                    prPanel.showGenericError()
                }
            }
        }
    }

    private fun BitbucketCloud.installAddOnViewUrl(username: String, addOnKey: String) =
            baseUri.resolve("/account/user/$username/addon-directory?addon=$addOnKey")
}

class FindCommitRelatedPullRequestsGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            object : FindCommitRelatedPullRequestsAction(),
                    GutterCommitDataProvider by DefaultGutterCommitDataProvider(annotation) {

                override fun getBitbucketRepositoryRevision(event: AnActionEvent): Pair<BitbucketRepository, Revision>? {
                    val (bitbucketRepository, _) = super.getBitbucketRepositoryRevision(event) ?: return null
                    val (_, _, lineRevision) = getGutterCommitData(event) ?: return null
                    return lineRevision?.let { Pair(bitbucketRepository, lineRevision) }
                }
            }
}
