package com.atlassian.bitbucket.linky.repository

import com.atlassian.bitbucket.linky.Revision
import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import git4idea.commands.Git
import git4idea.commands.GitCommand
import git4idea.commands.GitLineHandler
import git4idea.repo.GitRepository
import git4idea.repo.GitRepositoryChangeListener
import java.util.concurrent.ConcurrentHashMap

class GitRevisionPushStatusReporter(private val project: Project) : GitRepositoryChangeListener {

    private val outgoingRevisionsMap = ConcurrentHashMap<VirtualFile, Set<Revision>>()
    private val git by lazy { service<Git>() }

    override fun repositoryChanged(repository: GitRepository) {
        val lineHandler = GitLineHandler(project, repository.root, GitCommand.LOG).apply {
            addParameters("--branches", "--not", "--remotes", "--pretty=format:%H")
        }
        val result = git.runCommand(lineHandler)
        if (result.success()) {
            outgoingRevisionsMap[repository.root] = result.output.toSet()
        }
    }

    fun hasRevisionBeenPushed(repository: Repository, revision: Revision) =
        outgoingRevisionsMap.getOrDefault(repository.root, setOf()).contains(revision).not()
}
