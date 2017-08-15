package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.Revision
import com.atlassian.bitbucket.linky.actions.*
import com.atlassian.bitbucket.linky.repository.hasRevisionBeenPushed
import com.atlassian.bitbucket.linky.revisionHash
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.annotate.AnnotationGutterActionProvider
import com.intellij.openapi.vcs.annotate.FileAnnotation
import com.intellij.openapi.vcs.annotate.LineNumberListener
import com.intellij.openapi.vcs.history.VcsRevisionNumber
import com.intellij.openapi.vcs.impl.UpToDateLineNumberProviderImpl
import icons.BitbucketLinkyIcons.Actions.CopyBitbucketUrl
import icons.BitbucketLinkyIcons.Actions.OpenInBitbucket
import java.net.URI
import javax.swing.Icon

private val log = Logger.getInstance(LOGGER_NAME)

class CommitLinkGutterAction(text: String,
                             description: String,
                             icon: Icon,
                             private val annotation: FileAnnotation,
                             private val commitLinkAction: (Project, URI, Boolean) -> Unit)
    : DumbAwareAction(text, description, icon), LineNumberListener {

    private var lineNumber: Int = -1

    override fun consume(lineNumber: Int) {
        this.lineNumber = lineNumber
    }

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        if (ctx is LinkyFileActionContext) {
            getLineNumberAndRevision(ctx)?.let { (actualLineNumber, lineRevisionNumber) ->
                val linkyFile = ctx.linkyFile
                ctx.getLinky()
                        ?.getCommitViewUri(lineRevisionNumber, linkyFile, actualLineNumber + 1)
                        ?.let { uri ->
                            val revisionNotPushed = !linkyFile.repository.hasRevisionBeenPushed(linkyFile.revision)
                            if (revisionNotPushed) {
                                showRevisionNotPushedError(ctx.project, linkyFile.repository, linkyFile.revision)
                            }
                            commitLinkAction.invoke(ctx.project, uri, revisionNotPushed)
                        }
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

    private fun getLineNumberAndRevision(linkyFileActionContext: LinkyFileActionContext): Pair<Int, Revision>? {
        val actualLineNumber = getActualLineNumber(linkyFileActionContext)
        return actualLineNumber.takeIf { it >= 0 }?.let { lineNumber ->
            annotation.getLineRevisionNumber(lineNumber)
                    ?.let(VcsRevisionNumber::revisionHash)
                    ?.let { revision -> Pair(lineNumber, revision) }
        }
    }

    private fun getActualLineNumber(ctx: LinkyFileActionContext) =
            FileDocumentManager.getInstance().getDocument(ctx.linkyFile.virtualFile)
                    ?.let { UpToDateLineNumberProviderImpl(it, ctx.project).getLineNumber(lineNumber) } ?: -1
}

class OpenCommitInBitbucketGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            CommitLinkGutterAction("Open Commit in Bitbucket", "Open selected Commit in Bitbucket", OpenInBitbucket, annotation)
            { project, uri, warn -> openUriInBrowser(project, uri, warn) }
}

class CopyCommitLinkGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            CommitLinkGutterAction("Copy Bitbucket Commit link", "Copy URL for Bitbucket Commit view of the selected commit", CopyBitbucketUrl, annotation)
            { project, uri, warn -> copyToClipboard(project, uri.toASCIIString(), warn) }
}
