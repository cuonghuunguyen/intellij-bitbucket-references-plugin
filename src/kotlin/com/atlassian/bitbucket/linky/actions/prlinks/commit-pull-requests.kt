package com.atlassian.bitbucket.linky.actions.prlinks

import com.atlassian.bitbucket.cloud.rest.AddOnMissingException
import com.atlassian.bitbucket.cloud.rest.BitbucketCloudApi
import com.atlassian.bitbucket.cloud.rest.pullrequest.PullRequest
import com.atlassian.bitbucket.linky.BitbucketRepository
import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.actions.LinkyCommitActionContext
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.authenticated.CloudAuthenticationHelper
import com.atlassian.bitbucket.linky.actions.authenticated.UserCanceledActionException
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.atlassian.bitbucket.linky.actions.showBitbucketCloudAddOnRequiredError
import com.atlassian.bitbucket.linky.hosting.BitbucketCloud
import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.changes.ui.ChangesViewContentManager
import com.intellij.openapi.wm.ToolWindowId
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.content.impl.ContentImpl
import rx.Completable
import rx.Observable
import rx.Single
import rx.schedulers.Schedulers
import java.net.URI


private val log = logger()

class FindCommitRelatedPullRequestsAction : DumbAwareAction() {

    override fun update(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        event.presentation.isEnabledAndVisible =
                (ctx is LinkyCommitActionContext || ctx is LinkyFileActionContext) &&
                        ctx.getBitbucketRepository() is BitbucketRepository.Cloud
    }

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        val (project, revision, repository) =
                when (ctx) {
                    is LinkyCommitActionContext -> Triple(ctx.project, ctx.revision, ctx.repository)
                    is LinkyFileActionContext -> Triple(ctx.project, ctx.linkyFile.revision, ctx.linkyFile.repository)
                    else -> return
                }

        val cloudRepository = (ctx.getBitbucketRepository() as BitbucketRepository.Cloud)
        val cloud = cloudRepository.hosting

        val restClientProvider = repository.project.service<BitbucketRestClientProvider>()
        val cloudAuthHelper = repository.project.service<CloudAuthenticationHelper>()

        fun listPullRequestsUsingAddOnOfUser(restClient: BitbucketCloudApi, user: String) =
                restClient.repository(cloudRepository.owner, cloudRepository.slug)
                        .commit(revision)
                        .relatedPullRequests(user)

        val listPullRequests = cloudAuthHelper.cloudAuthenticatedAction("list related pull requests", cloud) {
            Single.fromCallable { restClientProvider.bitbucketCloudRestClient(cloud, true) }
                    .flatMapObservable { restClient ->
                        val authenticatedUsername = restClientProvider.bitbucketCloudAuthenticatedUsername(cloud)
                        listPullRequestsUsingAddOnOfUser(restClient, authenticatedUsername)
                                .onErrorResumeNext { error ->
                                    if (error is AddOnMissingException && authenticatedUsername != cloudRepository.owner) {
                                        listPullRequestsUsingAddOnOfUser(restClient, cloudRepository.owner)
                                    } else {
                                        Observable.error(error)
                                    }
                                }
                    }
                    .toList()
                    .flatMapCompletable { list -> Completable.fromAction { showPullRequests(project, revision, list) } }
                    .toCompletable()
                    .onErrorComplete { error ->
                        return@onErrorComplete if (error is AddOnMissingException) {
                            val authenticatedUsername = restClientProvider.bitbucketCloudAuthenticatedUsername(cloud)
                            val addOn = error.addOn
                            val installViewUrl = cloud.installAddOnViewUrl(authenticatedUsername, addOn.key)
                            showBitbucketCloudAddOnRequiredError(project, "find pull requests for the selected commit", addOn, installViewUrl)
                            true
                        } else {
                            false
                        }
                    }
        }

        listPullRequests
                .onErrorComplete { error ->
                    if (error is UserCanceledActionException) {
                        log.info("User canceled listing pull requests related to commit '$revision': ${error.message}")
                    } else {
                        log.error("Failed to list pull requests related to commit '$revision'", error)
                    }
                    return@onErrorComplete true
                }
                .subscribeOn(Schedulers.io())
                .subscribe()
    }

    private fun showPullRequests(project: Project, revision: Revision, pullRequests: List<PullRequest>) {
        val vcsToolWindow = ToolWindowManager.getInstance(project).getToolWindow(ToolWindowId.VCS);
        val changesViewContentManager = ChangesViewContentManager.getInstance(project);
        val commitPullRequestsPanel = CommitPullRequestsPanel(vcsToolWindow.contentManager)

        ApplicationManager.getApplication().invokeLater {
            changesViewContentManager.addContent(ContentImpl(commitPullRequestsPanel, "PRs for: $revision", true))
        }

        Thread.sleep(5000)

        ApplicationManager.getApplication().invokeLater {
            commitPullRequestsPanel.showPullRequests(pullRequests)
        }
    }
}

private fun BitbucketCloud.installAddOnViewUrl(username: String, addOnKey: String): URI =
        baseUri.resolve("/account/user/$username/addon-directory?addon=$addOnKey")
