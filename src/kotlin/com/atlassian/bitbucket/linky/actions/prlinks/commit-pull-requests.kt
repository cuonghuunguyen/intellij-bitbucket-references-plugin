package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.cloud.rest.AddOnMissingException
import com.atlassian.bitbucket.cloud.rest.BitbucketCloud
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.commit.PullRequestLinksAreIndexing
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthNotConfiguredException
import com.atlassian.bitbucket.cloud.rest.user.User
import com.atlassian.bitbucket.linky.BitbucketRepository
import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.actions.LinkyCommitActionContext
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.authenticated.CloudAuthenticator
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.atlassian.bitbucket.linky.coroutines.Background
import com.atlassian.bitbucket.linky.coroutines.UI
import com.atlassian.bitbucket.linky.coroutines.selectFirstSuccessful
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
import kotlinx.coroutines.async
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
    private fun showPullRequestsForCommit(cloudRepository: BitbucketRepository.Cloud, revision: Revision) = launch {
        val project = cloudRepository.repository.project
        val cloud = cloudRepository.hosting

        val cloudAuthHelper = project.service<CloudAuthenticator>()

        fun asyncGetRelatedPullRequests(restClient: BitbucketCloudApi, addOnUser: String) = async {
            restClient.repository(cloudRepository.owner, cloudRepository.slug)
                    .commit(revision)
                    .getRelatedPullRequests(addOnUser)
        }

        cloudAuthHelper(cloud, "list related pull requests") { restClient ->
            val prPanel = showRelatedPullRequestsToolWindow(project, revision)
            launch(Background) {
                val user = restClient.users().self()
                val deferredList = listOf(user.username, cloudRepository.owner)
                        .distinct()
                        .map { asyncGetRelatedPullRequests(restClient, it) }

                val (prList, errors) = selectFirstSuccessful(deferredList)
                if (prList == null) {
                    showError(cloud, user, prPanel, errors.mapNotNull { it.getCompletionExceptionOrNull() })
                } else {
                    launch(UI) { prPanel.showPullRequests(prList.sortedBy { it.id }) }
                }
            }
        }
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

    private fun showError(cloud: BitbucketCloud,
                          user: User,
                          prPanel: CommitPullRequestsPanel,
                          errors: List<Throwable>) {
        val prLinksIndexingError = errors.firstOfTypeOrNull<PullRequestLinksAreIndexing>()
        val authenticationError = errors.firstOfTypeOrNull<OAuthNotConfiguredException>()
        val addOnMissingError = errors.firstOfTypeOrNull<AddOnMissingException>()
        val ioError = errors.firstOfTypeOrNull<IOException>()
        launch(UI) {
            when {
                prLinksIndexingError != null -> launch(UI) { prPanel.showPullRequestsAreBeingIndexed() }
                authenticationError != null -> {
                    prPanel.showAuthenticationRequiredError()
                    throw authenticationError
                }
                addOnMissingError != null -> {
                    val addOn = addOnMissingError.addOn
                    val installAddOnUrl = cloud.installAddOnViewUrl(user.username, addOn.key)
                    prPanel.showAddOnMissingError(addOn, installAddOnUrl)
                }
                ioError != null -> {
                    log.warn("Failed to fetch related Pull Requests from $cloud", ioError)
                    prPanel.showNetworkError()
                }
                else -> {
                    log.error("Failed to fetch related Pull Requests from $cloud")
                    errors.forEachIndexed { index, error -> log.warn("Attempt #$index to fetch Pull Requests failed", error) }
                    prPanel.showGenericError()
                }
            }
        }
    }

    private inline fun <reified T> List<Any>.firstOfTypeOrNull(): T? = firstOrNull { it is T }?.let { it as T }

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
