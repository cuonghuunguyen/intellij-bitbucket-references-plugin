package com.atlassian.bitbucket.linky.repository

import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.isHgAvailable
import com.atlassian.bitbucket.linky.logger
import com.intellij.dvcs.repo.Repository
import com.intellij.openapi.components.AbstractProjectComponent
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import git4idea.commands.Git
import git4idea.commands.GitCommand
import git4idea.commands.GitLineHandler
import org.zmlx.hg4idea.HgUpdater
import org.zmlx.hg4idea.HgVcs
import org.zmlx.hg4idea.execution.HgRemoteCommandExecutor
import java.util.concurrent.ConcurrentHashMap

private val log = logger()

class GitRevisionPushStatusReporter {
    private val git = service<Git>()

    fun hasRevisionBeenPushed(repository: Repository, revision: Revision): Boolean {
        val lineHandler = GitLineHandler(repository.project, repository.root, GitCommand.BRANCH).apply {
            addParameters("-r") // only list remote branches containing the revision
            addParameters("--contains", revision)
        }

        val commandResult = git.runCommand(lineHandler)

        return commandResult.success() && // commit object exists locally
                !commandResult.output.isEmpty() // at least one remote branch is listed in the output
    }
}

class HgRevisionPushStatusReporter(private val outgoingRevisionsProvider: HgOutgoingRevisionsProvider) {
    fun hasRevisionBeenPushed(repository: Repository, revision: Revision) =
            outgoingRevisionsProvider.listOutgoingRevisions(repository)?.contains(revision)?.let { !it }
}

interface HgOutgoingRevisionsProvider {
    fun listOutgoingRevisions(repository: Repository): Set<Revision>?
}

class DefaultHgOutgoingRevisionsProvider(private val project: Project) :
        AbstractProjectComponent(project), HgOutgoingRevisionsProvider {

    private val outgoingRevisionsMap = ConcurrentHashMap<VirtualFile, Set<Revision>>()
    private val revisionPrefix = "#-"

    override fun initComponent() =
            if (isHgAvailable()) {
                project.messageBus.connect()
                        .subscribe(HgVcs.STATUS_TOPIC, HgUpdater { project, root ->
                            root?.let { updateOutgoingRevisions(project, it) }
                        })
            } else {
            }

    override fun listOutgoingRevisions(repository: Repository): Set<Revision> {
        return outgoingRevisionsMap[repository.root] ?: setOf()
    }

    private fun updateOutgoingRevisions(project: Project, root: VirtualFile) {
        log.debug("Updating outgoing revisions for Mercurial repository at ${root.path}")
        val hgCommandExecutor = HgRemoteCommandExecutor(project, null, null, true)
        hgCommandExecutor.execute(root, "outgoing", listOf("--template", "$revisionPrefix{node}\n")) { result ->
            val outgoingRevisions = result?.outputLines
                    ?.filter { it.startsWith(revisionPrefix) }
                    ?.map { it.removePrefix(revisionPrefix) }
                    ?.toSet() ?: setOf<Revision>()
            outgoingRevisionsMap.put(root, outgoingRevisions)
        }
    }
}
