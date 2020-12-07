package com.atlassian.bitbucket.linky.repository

import com.atlassian.bitbucket.linky.logger
import com.intellij.openapi.components.service
import com.intellij.openapi.progress.util.BackgroundTaskUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import org.zmlx.hg4idea.HgUpdater
import org.zmlx.hg4idea.execution.HgRemoteCommandExecutor

private val log = logger()

class HgRevisionPushStatusListener : HgUpdater {
    private val revisionPrefix = "#-"

    override fun update(project: Project, root: VirtualFile?) {
        val repoRoot = root ?: return

        log.debug("Updating outgoing revisions for Mercurial repository at ${repoRoot.path}")
        BackgroundTaskUtil.executeOnPooledThread(
            project,
            Runnable {
                val executor = HgRemoteCommandExecutor(project, null, null, true)
                val result = executor.executeInCurrentThread(
                    repoRoot,
                    "outgoing",
                    listOf("--template", "$revisionPrefix{node}\n")
                )
                val outgoingRevisions = result
                    ?.outputLines
                    ?.filter { it.startsWith(revisionPrefix) }
                    ?.map { it.removePrefix(revisionPrefix) }
                    ?.toSet()
                    ?: emptySet()
                project.service<RevisionPushStatusService>().registerOutgoingRevisions(repoRoot, outgoingRevisions)
            }
        )
    }
}
