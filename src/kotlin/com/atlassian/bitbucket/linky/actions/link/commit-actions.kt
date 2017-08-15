package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.actions.*
import com.atlassian.bitbucket.linky.repository.hasRevisionBeenPushed
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import java.net.URI

private val log = Logger.getInstance(LOGGER_NAME)

open class CommitLinkAction(private val commitLinkAction: (Project, URI, Boolean) -> Unit) : DumbAwareAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        val (revision, repository) =
                if (ctx is LinkyCommitActionContext)
                    Pair(ctx.revision, ctx.repository)
                else if (ctx is LinkyFileActionContext)
                    Pair(ctx.linkyFile.revision, ctx.linkyFile.repository)
                else return
        ctx.getLinky()
                ?.getCommitViewUri(revision)
                ?.let { uri ->
                    val revisionNotPushed = !repository.hasRevisionBeenPushed(revision)
                    if (revisionNotPushed) {
                        showRevisionNotPushedError(repository.project, repository, revision)
                    }
                    commitLinkAction.invoke(repository.project, uri, revisionNotPushed)
                }
    }

    override fun update(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        event.presentation.isEnabledAndVisible =
                (ctx is LinkyCommitActionContext || ctx is LinkyFileActionContext) && ctx.getLinky() != null
    }
}

class OpenCommitInBitbucketAction : CommitLinkAction({ project, uri, warn ->
    openUriInBrowser(project, uri, warn)
})


class CopyCommitLinkAction : CommitLinkAction({ project, uri, warn ->
    copyToClipboard(project, uri.toASCIIString(), warn)
})
