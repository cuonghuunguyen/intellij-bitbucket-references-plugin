package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.LinesSelection
import com.atlassian.bitbucket.linky.LinkyFile
import com.atlassian.bitbucket.linky.actions.*
import com.atlassian.bitbucket.linky.icons.BitbucketLinkyIcons.Actions.FileCopyUrl
import com.atlassian.bitbucket.linky.icons.BitbucketLinkyIcons.Actions.FileOpen
import com.atlassian.bitbucket.linky.repository.hasRevisionBeenPushed
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import org.apache.commons.lang.StringEscapeUtils.escapeHtml
import javax.swing.Icon

private const val LINK_TEXT_MAX_LENGTH = 100

abstract class AbstractFileSourceViewAction(text: String, description: String, icon: Icon) :
        DumbAwareAction(text, description, icon) {

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        if (ctx is LinkyFileActionContext) {
            val editor = CommonDataKeys.EDITOR.getData(event.dataContext)
            val lineSelections = editor?.let { getLineSelections(it) } ?: listOf()
            val linkyFile = ctx.linkyFile
            ctx.getLinky()
                    ?.getSourceViewUri(linkyFile, lineSelections)
                    ?.let { uri ->
                        val revisionNotPushed = !linkyFile.repository.hasRevisionBeenPushed(linkyFile.revision)
                        if (revisionNotPushed) {
                            showLinkToLocalRevisionError(ctx.project, linkyFile.repository)
                        }
                        val link = Link(uri, getLinkText(linkyFile, editor))
                        actionPerformed(ctx.project, link, revisionNotPushed)
                    }
        }
    }

    override fun update(event: AnActionEvent) {
        val actionContext = event.linkyActionContext()
        event.presentation.isEnabledAndVisible =
                actionContext is LinkyFileActionContext && actionContext.getLinky() != null
    }

    protected abstract fun actionPerformed(project: Project, link: Link, warn: Boolean)

    private fun getLineSelections(editor: Editor): List<LinesSelection> =
            with(editor.selectionModel) {
                blockSelectionStarts.zip(blockSelectionEnds)
                        .map { (start, end) -> getLineSelection(editor.document, start, end) }
                        .filterNotNull()
            }

    private fun getLineSelection(document: Document,
                                 selectionStartOffset: Int,
                                 selectionEndOffset: Int): LinesSelection? {
        var startLineNumber = document.getLineNumber(selectionStartOffset)
        val startLineEndOffset = document.getLineEndOffset(startLineNumber)
        // exclude first line if selection starts from its very end
        if (selectionStartOffset == startLineEndOffset) {
            startLineNumber++
        }

        var endLineNumber = document.getLineNumber(selectionEndOffset)
        val endLineStartOffset = document.getLineStartOffset(endLineNumber)
        // exclude last line if selection ends on its very beginning
        if (selectionEndOffset == endLineStartOffset) {
            endLineNumber--
        }

        return if (startLineNumber <= endLineNumber) LinesSelection.of(startLineNumber + 1, endLineNumber + 1) else null
    }

    private fun getLinkText(linkyFile: LinkyFile, editor: Editor?): String {
        if (editor?.caretModel?.caretCount == 1) {
            val text = editor.selectionModel.selectedText?.trim() ?: ""
            if (text.isNotBlank() &&
                    text.length <= LINK_TEXT_MAX_LENGTH &&
                    !text.contains(Regex("[^ -~]+"))) {
                return escapeHtml(text)
            }
        }
        return linkyFile.name
    }
}

class CopyFileUrlInBitbucketAction : AbstractFileSourceViewAction(
        "Copy Bitbucket link", "Copy URL for Bitbucket Source view of the current file", FileCopyUrl) {
    override fun actionPerformed(project: Project, link: Link, warn: Boolean) {
        copyToClipboard(project, link, warn)
    }
}

class OpenFileInBitbucketAction : AbstractFileSourceViewAction(
        "Open in Bitbucket", "Open Bitbucket Source view of the current file", FileOpen) {
    override fun actionPerformed(project: Project, link: Link, warn: Boolean) {
        openUriInBrowser(project, link, warn)
    }
}

