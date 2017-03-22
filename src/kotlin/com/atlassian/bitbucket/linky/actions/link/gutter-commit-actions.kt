package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.action.ActionUtil
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageType
import com.intellij.openapi.vcs.annotate.AnnotationGutterActionProvider
import com.intellij.openapi.vcs.annotate.FileAnnotation
import com.intellij.openapi.vcs.annotate.LineNumberListener
import com.intellij.openapi.vcs.history.VcsRevisionNumber
import com.intellij.openapi.vcs.impl.UpToDateLineNumberProviderImpl
import icons.BitbucketLinkyIcons.Actions.CopyBitbucketUrl
import icons.BitbucketLinkyIcons.Actions.OpenInBitbucket
import java.awt.datatransfer.StringSelection
import java.net.URI
import javax.swing.Icon

private val log = Logger.getInstance(LOGGER_NAME)

class CommitLinkGutterAction(text: String,
                             description: String,
                             icon: Icon,
                             private val annotation: FileAnnotation,
                             private val commitLinkAction: (Project, URI) -> Unit)
    : DumbAwareAction(text, description, icon), LineNumberListener {

    private var lineNumber: Int = -1

    override fun consume(lineNumber: Int) {
        this.lineNumber = lineNumber
    }

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        if (ctx is LinkyFileActionContext) {
            getLineNumberAndRevision(ctx)?.let { (actualLineNumber, lineRevisionNumber) ->
                ctx.getLinky()
                        ?.getCommitViewUri(prepareRevisionHash(lineRevisionNumber), ctx.file, actualLineNumber + 1)
                        ?.let { commitLinkAction.invoke(ctx.project, it) }
            }
        }
    }

    override fun update(event: AnActionEvent) {
        val actionContext = event.linkyActionContext()
        if (actionContext is LinkyFileActionContext &&
                actionContext.getLinky() != null) {
            event.presentation.isVisible = true
            event.presentation.isEnabled = getLineNumberAndRevision(actionContext) != null
        } else {
            event.presentation.isEnabledAndVisible = false
        }
    }

    private fun getLineNumberAndRevision(linkyFileActionContext: LinkyFileActionContext): Pair<Int, VcsRevisionNumber>? {
        val actualLineNumber = getActualLineNumber(linkyFileActionContext)
        return actualLineNumber.takeIf { it >= 0 }?.let { lineNumber ->
            annotation.getLineRevisionNumber(lineNumber)?.let { revisionNumber ->
                Pair(lineNumber, revisionNumber)
            }
        }
    }

    private fun getActualLineNumber(linkyFileActionContext: LinkyFileActionContext) =
            FileDocumentManager.getInstance().getDocument(linkyFileActionContext.file.virtualFile)?.let {
                UpToDateLineNumberProviderImpl(it, linkyFileActionContext.project).getLineNumber(lineNumber)
            } ?: -1

    private fun prepareRevisionHash(vcsRevisionNumber: VcsRevisionNumber) =
            vcsRevisionNumber.asString()
                    // hg revision hash is prefixed with revision number separated by colon
                    .substringAfter(':')
}

class OpenCommitInBitbucketGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            CommitLinkGutterAction("Open Commit in Bitbucket", "Open selected Commit in Bitbucket", OpenInBitbucket, annotation)
            { project, uri ->
                ActionUtil.openUriInBrowser(project, uri)
            }
}

class CopyCommitLinkGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            CommitLinkGutterAction("Copy Bitbucket Commit link", "Copy URL for Bitbucket Commit view of the selected commit", CopyBitbucketUrl, annotation)
            { project, uri ->
                val toCopy = uri.toASCIIString()
                CopyPasteManager.getInstance().setContents(StringSelection(toCopy))
                ActionUtil.showStatusBarPopupMessage(project, MessageType.INFO, toCopy + " has been copied")
            }
}
