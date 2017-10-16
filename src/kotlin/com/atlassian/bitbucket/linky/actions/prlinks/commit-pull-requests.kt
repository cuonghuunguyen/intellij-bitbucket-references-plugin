package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.linky.BitbucketRepository
import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.actions.LinkyCommitActionContext
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.authenticated.CloudAuthenticator
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.atlassian.bitbucket.linky.coroutines.selectFirstSuccessful
import com.atlassian.bitbucket.linky.gutter.DefaultGutterCommitDataProvider
import com.atlassian.bitbucket.linky.gutter.GutterCommitDataProvider
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.annotate.AnnotationGutterActionProvider
import com.intellij.openapi.vcs.annotate.FileAnnotation
import com.intellij.openapi.wm.ToolWindowId
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.content.ContentFactory
import icons.BitbucketLinkyIcons
import kotlinx.coroutines.experimental.CommonPool
import kotlinx.coroutines.experimental.async
import kotlinx.coroutines.experimental.launch
import kotlinx.coroutines.experimental.rx1.awaitSingle
import com.atlassian.bitbucket.linky.coroutines.EDT as UI

open class FindCommitRelatedPullRequestsAction : DumbAwareAction(
        "Find related Pull Requests", "Find Pull Requests that reviewed the selected commit", BitbucketLinkyIcons.Bitbucket) {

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

    private fun showPullRequestsForCommit(bitbucketRepository: BitbucketRepository, revision: Revision) = launch(CommonPool) {
        if (canShowPullRequestsForCommit(bitbucketRepository, revision).not()) {
            throw IllegalStateException("Can't show Pull Requests for $revision in this repository")
        }

        val project = bitbucketRepository.repository.project
        val cloudRepository = bitbucketRepository as BitbucketRepository.Cloud
        val cloud = cloudRepository.hosting

        val cloudAuthHelper = project.service<CloudAuthenticator>()

        fun asyncGetRelatedPullRequests(restClient: BitbucketCloudApi, addOnUser: String) = async(CommonPool) {
            restClient.repository(cloudRepository.owner, cloudRepository.slug)
                    .commit(revision)
                    .relatedPullRequests(addOnUser)
                    .toList()
                    .awaitSingle()
        }

        cloudAuthHelper(cloud, "list related pull requests") { restClient, user ->
            val prPanel = showRelatedPullRequestsToolWindow(project, revision)

            launch(CommonPool) {
                val deferredList = listOf(user, cloudRepository.owner)
                        .distinct()
                        .map { asyncGetRelatedPullRequests(restClient, it) }

                val (prList, errors) = selectFirstSuccessful(deferredList)

                if (prList == null) {
                    // TODO analyze error case
                } else {
                    launch(UI) { prPanel.showPullRequests(prList) }
                }
            }
        }
    }

    private fun showRelatedPullRequestsToolWindow(project: Project, revision: Revision): CommitPullRequestsPanel {
        val vcsToolWindow = ToolWindowManager.getInstance(project).getToolWindow(ToolWindowId.VCS);
        val commitPullRequestsPanel = CommitPullRequestsPanel(vcsToolWindow.contentManager)

        val revisionDisplayName = revision.substring(0, minOf(revision.length, 7))
        val tabTitle = "Pull Requests for $revisionDisplayName"

        launch(UI) {
            val content = ContentFactory.SERVICE.getInstance()
                    .createContent(commitPullRequestsPanel, tabTitle, true)
            vcsToolWindow.contentManager.addContent(content)
            vcsToolWindow.contentManager.setSelectedContent(content, true)
            if (vcsToolWindow.isActive.not()) {
                vcsToolWindow.activate(null)
            }
        }

        return commitPullRequestsPanel
    }


//        Single.fromCallable { }
//                .flatMapObservable { restClient ->
//                    val authenticatedUsername = restClientProvider.bitbucketCloudAuthenticatedUsername(cloud)
//                    listPullRequestsUsingAddOnOfUser(restClient, authenticatedUsername)
//                            .onErrorResumeNext { error ->
//                                if (error is AddOnMissingException && authenticatedUsername != cloudRepository.owner) {
//                                    listPullRequestsUsingAddOnOfUser(restClient, cloudRepository.owner)
//                                } else {
//                                    Observable.error(error)
//                                }
//                            }
//                }
//                .toList()
//                .flatMapCompletable { list -> Completable.fromAction { showPullRequests(project, revision, list) } }
//                .toCompletable()
//                .onErrorComplete { error ->
//                    return@onErrorComplete if (error is AddOnMissingException) {
//                        val authenticatedUsername = restClientProvider.bitbucketCloudAuthenticatedUsername(cloud)
//                        val addOn = error.addOn
//                        val installViewUrl = cloud.installAddOnViewUrl(authenticatedUsername, addOn.key)
//                        showBitbucketCloudAddOnRequiredError(project, "find pull requests for the selected commit", addOn, installViewUrl)
//                        true
//                    } else {
//                        false
//                    }
//                }
//    }
//
//    listPullRequests
//    .onErrorComplete
//    {
//        error ->
//        if (error is UserCanceledActionException) {
//            log.info("User canceled listing pull requests related to commit '$revision': ${error.message}")
//        } else {
//            log.error("Failed to list pull requests related to commit '$revision'", error)
//        }
//        return@onErrorComplete true
//    }
//    .subscribeOn(Schedulers.io())
//    .subscribe()
//}
//
//private fun BitbucketCloud.installAddOnViewUrl(username: String, addOnKey: String): URI =
//        baseUri.resolve("/account/user/$username/addon-directory?addon=$addOnKey")

}

class FindCommitRelatedPullRequestsGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            object : FindCommitRelatedPullRequestsAction(),
                    GutterCommitDataProvider by DefaultGutterCommitDataProvider(annotation) {

                override fun getBitbucketRepositoryRevision(event: AnActionEvent): Pair<BitbucketRepository, Revision>? {
                    val (bitbucketRepository, r) = super.getBitbucketRepositoryRevision(event) ?: return null
                    val (ctx, actualLineNumber, lineRevision) = getGutterCommitData(event) ?: return null
                    return lineRevision?.let { Pair(bitbucketRepository, lineRevision) }
                }
            }
}
