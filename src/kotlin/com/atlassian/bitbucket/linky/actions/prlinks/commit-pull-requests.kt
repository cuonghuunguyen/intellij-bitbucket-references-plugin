package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.cloud.rest.AddOnMissingException
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudInstance
import com.atlassian.bitbucket.cloud.rest.commit.PullRequestLinksAreIndexing
import com.atlassian.bitbucket.cloud.rest.oauth.OAuthNotConfiguredException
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
import kotlinx.coroutines.experimental.CoroutineScope
import kotlinx.coroutines.experimental.async
import kotlinx.coroutines.experimental.launch
import kotlinx.coroutines.experimental.rx1.awaitSingle
import java.io.IOException
import kotlin.coroutines.experimental.CoroutineContext

private val log = logger()

open class FindCommitRelatedPullRequestsAction : CoroutineScope, DumbAwareAction(
        "Find related Pull Requests", "Find Pull Requests that reviewed the selected commit", PullRequestFind) {

    override val coroutineContext: CoroutineContext get() = Background

    override fun update(event: AnActionEvent) {
        val repositoryRevision = getBitbucketRepositoryRevision(event)
        event.presentation.isEnabledAndVisible =
                repositoryRevision != null && canShowPullRequestsForCommit(repositoryRevision.first, repositoryRevision.second)
    }

    override fun actionPerformed(event: AnActionEvent) {
        val (bitbucketRepository, revision) = getBitbucketRepositoryRevision(event) ?: return
        showPullRequestsForCommit(bitbucketRepository, revision)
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

    private fun canShowPullRequestsForCommit(bitbucketRepository: BitbucketRepository, revision: Revision) =
            bitbucketRepository is BitbucketRepository.Cloud // TODO and revision.isPushed()

    private fun showPullRequestsForCommit(bitbucketRepository: BitbucketRepository, revision: Revision) = launch(Background) {
        if (canShowPullRequestsForCommit(bitbucketRepository, revision).not()) {
            throw IllegalStateException("Can't show Pull Requests for $revision in this repository")
        }

        val project = bitbucketRepository.repository.project
        val cloudRepository = bitbucketRepository as BitbucketRepository.Cloud
        val cloud = cloudRepository.hosting

        val cloudAuthHelper = project.service<CloudAuthenticator>()

        fun asyncGetRelatedPullRequests(restClient: BitbucketCloudApi, addOnUser: String) = async {
            restClient.repository(cloudRepository.owner, cloudRepository.slug)
                    .commit(revision)
                    .relatedPullRequests(addOnUser)
                    .toList()
                    .awaitSingle()
        }

        cloudAuthHelper(cloud, "list related pull requests") { restClient, user ->
            val prPanel = showRelatedPullRequestsToolWindow(project, revision)
            launch(Background) {
                val deferredList = listOf(user, cloudRepository.owner)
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
        val vcsToolWindow = ToolWindowManager.getInstance(project).getToolWindow(ToolWindowId.VCS);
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

    private fun showError(cloud: BitbucketCloudInstance,
                          user: String,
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
                    val installAddOnUrl = cloud.installAddOnViewUrl(user, addOn.key)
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

    private fun BitbucketCloudInstance.installAddOnViewUrl(username: String, addOnKey: String) =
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
