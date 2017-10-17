package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.Constants.LOGGER_NAME
import com.atlassian.bitbucket.linky.actions.*
import com.atlassian.bitbucket.linky.gutter.DefaultGutterCommitDataProvider
import com.atlassian.bitbucket.linky.gutter.GutterCommitData
import com.atlassian.bitbucket.linky.gutter.GutterCommitDataProvider
import com.atlassian.bitbucket.linky.repository.hasRevisionBeenPushed
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.annotate.AnnotationGutterActionProvider
import com.intellij.openapi.vcs.annotate.FileAnnotation
import icons.BitbucketLinkyIcons.Actions.CopyBitbucketUrl
import icons.BitbucketLinkyIcons.Actions.OpenInBitbucket
import java.net.URI
import javax.swing.Icon

private val log = Logger.getInstance(LOGGER_NAME)

abstract class CommitLinkAction(text: String, description: String, icon: Icon,
                                private val commitLinkAction: (Project, URI, Boolean) -> Unit)
    : DumbAwareAction(text, description, icon) {

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        val (revision, repository) =
                when (ctx) {
                    is LinkyCommitActionContext -> Pair(ctx.revision, ctx.repository)
                    is LinkyFileActionContext -> Pair(ctx.linkyFile.revision, ctx.linkyFile.repository)
                    else -> return
                }

        getCommitViewUrl(event)?.let { uri ->
            val revisionNotPushed = !repository.hasRevisionBeenPushed(revision)
            if (revisionNotPushed) {
                showRevisionNotPushedError(repository.project, repository)
            }
            commitLinkAction.invoke(repository.project, uri, revisionNotPushed)
        }
    }

    override fun update(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        event.presentation.isVisible = (ctx is LinkyCommitActionContext || ctx is LinkyFileActionContext) && ctx.getLinky() != null
        event.presentation.isEnabled = event.presentation.isVisible && canPerformActionIfVisible(event)
    }

    internal open fun canPerformActionIfVisible(event: AnActionEvent) = true

    internal open fun getCommitViewUrl(event: AnActionEvent): URI? {
        val ctx = event.linkyActionContext()
        val revision =
                when (ctx) {
                    is LinkyCommitActionContext -> ctx.revision
                    is LinkyFileActionContext -> ctx.linkyFile.revision
                    else -> return null
                }
        return ctx.getLinky()?.getCommitViewUri(revision)
    }
}

open class OpenCommitInBitbucketAction : CommitLinkAction(
        "Open Commit in Bitbucket", "Open selected Commit in Bitbucket", OpenInBitbucket,
        { project, uri, warn -> openUriInBrowser(project, uri, warn) })


open class CopyCommitLinkAction : CommitLinkAction(
        "Copy Bitbucket Commit link", "Copy URL for Bitbucket Commit view of the selected commit", CopyBitbucketUrl,
        { project, uri, warn -> copyToClipboard(project, uri.toASCIIString(), warn) })

class OpenCommitInBitbucketGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            object : OpenCommitInBitbucketAction(),
                    GutterCommitDataProvider by DefaultGutterCommitDataProvider(annotation) {

                override fun canPerformActionIfVisible(event: AnActionEvent): Boolean = canPerformActionIfVisible(getGutterCommitData(event))

                override fun getCommitViewUrl(event: AnActionEvent) = getGutterCommitViewUrl(getGutterCommitData(event))
            }
}

class CopyCommitLinkGutterActionProvider : AnnotationGutterActionProvider {
    override fun createAction(annotation: FileAnnotation): AnAction =
            object : CopyCommitLinkAction(),
                    GutterCommitDataProvider by DefaultGutterCommitDataProvider(annotation) {

                override fun canPerformActionIfVisible(event: AnActionEvent): Boolean =
                        canPerformActionIfVisible(getGutterCommitData(event))

                override fun getCommitViewUrl(event: AnActionEvent) = getGutterCommitViewUrl(getGutterCommitData(event))
            }
}

private fun getGutterCommitViewUrl(gutterCommitData: GutterCommitData?): URI? {
    val (ctx, actualLineNumber, lineRevision) = gutterCommitData ?: return null
    val linky = ctx.getLinky() ?: return null
    if (actualLineNumber == null || lineRevision == null) {
        return null
    }

    return linky.getCommitViewUri(lineRevision, ctx.linkyFile, actualLineNumber + 1)
}

private fun canPerformActionIfVisible(gutterCommitData: GutterCommitData?): Boolean =
        gutterCommitData?.let { it.actualLineNumber != null && it.revision != null } ?: false
