package com.atlassian.bitbucket.linky.actions.link

import com.atlassian.bitbucket.linky.LinesSelection
import com.atlassian.bitbucket.linky.action.ActionUtil
import com.atlassian.bitbucket.linky.actions.LinkyFileActionContext
import com.atlassian.bitbucket.linky.actions.linkyActionContext
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageType
import java.awt.datatransfer.StringSelection
import java.net.URI


abstract class AbstractFileSourceViewAction : DumbAwareAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val ctx = event.linkyActionContext()
        if (ctx is LinkyFileActionContext) {
            val editor = CommonDataKeys.EDITOR.getData(event.dataContext)
            val lineSelections = editor?.let { getLineSelections(it) } ?: listOf()
            ctx.getLinky()
                    ?.getSourceViewUri(ctx.file, ctx.revision, lineSelections)
                    ?.let { actionPerformed(ctx.project, it) }
        }
    }

    override fun update(event: AnActionEvent) {
        val actionContext = event.linkyActionContext()
        event.presentation.isEnabledAndVisible =
                actionContext is LinkyFileActionContext && actionContext.getLinky() != null
    }

    protected abstract fun actionPerformed(project: Project, fileSourceViewUri: URI)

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
}

class CopyFileUrlInBitbucketAction : AbstractFileSourceViewAction() {
    override fun actionPerformed(project: Project, fileSourceViewUri: URI) {
        val toCopy = fileSourceViewUri.toASCIIString();
        CopyPasteManager.getInstance().setContents(StringSelection(toCopy));
        ActionUtil.showStatusBarPopupMessage(project, MessageType.INFO, toCopy + " has been copied");
    }
}

class OpenFileInBitbucketAction : AbstractFileSourceViewAction() {
    override fun actionPerformed(project: Project, fileSourceViewUri: URI) {
        ActionUtil.openUriInBrowser(project, fileSourceViewUri);
    }
}

