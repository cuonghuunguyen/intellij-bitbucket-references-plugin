package com.atlassian.bitbucket.linky.actions.pullrequest

import com.atlassian.bitbucket.linky.discovery.BitbucketRepositoriesService
import com.atlassian.bitbucket.linky.pullrequest.PullRequestService
import com.atlassian.bitbucket.linky.pullrequest.dialog.GitPullRequestDialog
import com.atlassian.bitbucket.server.rest.PullRequest
import com.intellij.dvcs.DvcsUtil
import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.components.ServiceManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vcs.VcsException
import com.intellij.openapi.vcs.changes.ChangeListManager
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import git4idea.GitUtil
import git4idea.GitVcs
import git4idea.actions.GitRepositoryAction
import git4idea.commands.Git
import git4idea.commands.GitCommandResult
import git4idea.commands.GitLineHandlerAdapter
import git4idea.commands.GitLineHandlerListener
import git4idea.repo.GitRepository
import git4idea.repo.GitRepositoryManager
import git4idea.reset.GitResetMode
import git4idea.util.GitUIUtil
import java.util.ArrayList

/*
 * This file was derived from code in https://github.com/ktisha/Crucible4IDEA/
 *
 * Copyright (c) 2013-2015 Ekaterina Tuzova (ktisha)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
 * documentation files (the "Software"), to deal in the Software without restriction, including without limitation
 * the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
 * and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions
 * of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT
 * LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO
 * EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN
 * AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
 * OR OTHER DEALINGS IN THE SOFTWARE.
 */
class GitReviewPullRequestAction : GitRepositoryAction() {

    override fun getActionName(): String {
        return "Review pull request"
    }

    @Throws(VcsException::class)
    override fun perform(project: Project,
                         gitRoots: List<VirtualFile>,
                         defaultRoot: VirtualFile,
                         affectedRoots: MutableSet<VirtualFile>,
                         exceptions: List<VcsException>) {

        val pullRequestService = ServiceManager.getService(project, PullRequestService::class.java)

        if (pullRequestService.getReviewedPullRequest() == null) {
            reviewPullRequest(project, gitRoots, defaultRoot, affectedRoots)
        } else {
            exitPullRequestReview(project, gitRoots, defaultRoot, affectedRoots)
        }
    }

    private fun exitPullRequestReview(project: Project, gitRoots: List<VirtualFile>, defaultRoot: VirtualFile, affectedRoots: MutableSet<VirtualFile>) {
        showError(project, "Exit pull request review")
        ServiceManager.getService(project, PullRequestService::class.java).stopReviewingPullRequest()
    }

    private fun reviewPullRequest(project: Project, gitRoots: List<VirtualFile>, defaultRoot: VirtualFile, affectedRoots: MutableSet<VirtualFile>) {
        val changeListManager = ChangeListManager.getInstance(project)
        val allChanges = changeListManager.allChanges
        if (allChanges.isNotEmpty()) {
            showError(project, "You have unsaved changes.  Please save/stash your work first.")
            return
        }

        if (gitRoots.size > 1) {
            showError(project, "Unable to work with multiple git roots.")
            return
        }

        val repositoryManager = GitUtil.getRepositoryManager(project)
        val repository = repositoryManager.getRepositoryForRoot(defaultRoot)
        if (repository == null) {
            showError(project, "Unable to get repository for git root.")
            return
        }

        val previousBranch = repository.currentBranch
        if (previousBranch == null) {
            showError(project, "Unable to save current branch.")
            return
        }

        val remote = GitUtil.findRemoteByName(repository, "origin")
        if (remote == null) {
            showError(project, "Couldn't find remote named 'origin'")
            return
        }

        // TODO: In order to get the benefit of the credentials cache, I really want to use the http(s) remote
        val remoteUrl = remote.firstUrl
        if (remoteUrl == null) {
            showError(project, "URL to remote was null")
            return
        }

        val pullRequest = displayDialog(project, repository) ?: return

        object : Task.Backgroundable(project, "Setting up pull request review", false) {
            override fun run(indicator: ProgressIndicator) {
                val git = ServiceManager.getService(Git::class.java)
                val accessToken = DvcsUtil.workingTreeChangeStarted(project)
                try {
                    val remoteRef = String.format("refs/pull-requests/%d/merge", pullRequest.id)
                    val localRef = String.format("pull-requests/%d/merge", pullRequest.id)

                    val lineListener = GitLineHandlerAdapter()
                    val lineListeners = listOf<GitLineHandlerListener>(lineListener)

                    // TODO: I should probably check that the ref exists on the remote... (though we get a nice error dialog if it doesn't)

                    // git branch --delete -f pull-requests/<PR_ID>/merge
                    // We don't care if this fails (which it will if the ref doesn't already exist) so don't check the result code
                    git.branchDelete(repository, localRef, true, lineListener)

                    // TODO: The fetch will fail if we're already on the branch.  It'd be nice if we aren't on the branch and just on the commit
                    // git fetch origin refs/pull-requests/<PR_ID>/merge:pull-requests/<PR_ID>/merge
                    var result = git.fetch(repository, remote, lineListeners, remoteRef + ":" + localRef)
                    if (!result.success()) {
                        handleError(result, project, repositoryManager, defaultRoot)
                        return
                    }

                    // git checkout pull-requests/<PR_ID>/merge
                    result = git.checkout(repository, localRef, null, false, false, lineListener)
                    if (!result.success()) {
                        handleError(result, project, repositoryManager, defaultRoot)
                        return
                    }

                    // git reset --soft HEAD^
                    result = git.reset(repository, GitResetMode.SOFT, "HEAD^", lineListener)
                    if (!result.success()) {
                        handleError(result, project, repositoryManager, defaultRoot)
                        return
                    }

                    affectedRoots.add(defaultRoot)

                    handleResult(result, project, repository, affectedRoots)

                    ServiceManager.getService(project, PullRequestService::class.java).reviewPullRequest(pullRequest, previousBranch)
                } finally {
                    DvcsUtil.workingTreeChangeFinished(project, accessToken)
                }
            }
        }.queue()
    }

    override fun executeFinalTasksSynchronously(): Boolean {
        return false
    }

    private fun displayDialog(project: Project, repository: Repository): PullRequest? {
        val bitbucketRepositoriesService = project.getComponent(BitbucketRepositoriesService::class.java)
        val bitbucketRepository = bitbucketRepositoriesService.getBitbucketRepository(repository)
        if (bitbucketRepository != null) {
            val pullRequestService = ServiceManager.getService(project, PullRequestService::class.java)
            val dialog = GitPullRequestDialog(project, pullRequestService, bitbucketRepository)
            dialog.show()

            if (!dialog.isOK) {
                return null
            }

            return dialog.selectedPullRequest
        } else {
            return null
        }
    }

    private fun handleResult(result: GitCommandResult, project: Project, repository: GitRepository, affectedRoots: Set<VirtualFile>) {
        val repositoryManager = GitUtil.getRepositoryManager(project)
        val root = repository.root
        if (result.success()) {
            VfsUtil.markDirtyAndRefresh(false, true, false, root)
            val exceptions = ArrayList<VcsException>()
            repositoryManager.updateRepository(root)
            val gitVcs = GitVcs.getInstance(project)
            if (gitVcs == null) {
                showError(project, "Git VCS is null")
                return
            }
            runFinalTasks(project, gitVcs, affectedRoots, actionName, exceptions)
        } else {
            handleError(result, project, repositoryManager, root)
        }
    }

    private fun handleError(result: GitCommandResult, project: Project, repositoryManager: GitRepositoryManager, root: VirtualFile) {
        GitUIUtil.notifyError(project, "Git $actionName Failed", result.errorOutputAsJoinedString, true, asException(result.exception))
        repositoryManager.updateRepository(root)
    }

    private fun asException(throwable: Throwable?): Exception? {
        if (throwable == null) {
            return null
        } else if (throwable is Exception) {
            return throwable
        } else {
            return RuntimeException(throwable.message, throwable)
        }
    }

    private fun showError(project: Project, message: String) {
        Messages.showMessageDialog(project, message, "Review pull request", Messages.getErrorIcon())
    }
}


