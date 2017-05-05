package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.action.ActionUtil
import com.atlassian.bitbucket.linky.actions.LinkyCommitActionContext
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageType
import java.awt.datatransfer.StringSelection
import java.net.URI

private val log = Logger.getInstance(LOGGER_NAME)

open class CommitLinkAction(private val commitLinkAction: (Project, URI) -> Unit) : DumbAwareAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        val (revision, project) =
                if (ctx is LinkyCommitActionContext)
                    Pair(ctx.revision, ctx.project)
                else if (ctx is LinkyFileActionContext)
                    Pair(ctx.linkyFile.revision, ctx.project)
                else return
        ctx.getLinky()
                ?.getCommitViewUri(revision)
                ?.let { commitLinkAction.invoke(project, it) }
    }

    override fun update(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        event.presentation.isEnabledAndVisible =
                (ctx is LinkyCommitActionContext || ctx is LinkyFileActionContext) && ctx.getLinky() != null
    }
}

class OpenCommitInBitbucketAction : CommitLinkAction({ project, uri ->
    ActionUtil.openUriInBrowser(project, uri)
})


class CopyCommitLinkAction : CommitLinkAction({ project, uri ->
    val toCopy = uri.toASCIIString()
    CopyPasteManager.getInstance().setContents(StringSelection(toCopy))
    ActionUtil.showStatusBarPopupMessage(project, MessageType.INFO, toCopy + " has been copied")
})
