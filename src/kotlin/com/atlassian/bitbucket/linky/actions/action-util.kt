package com.atlassian.bitbucket.linky.actions

import com.intellij.ide.BrowserUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.util.ProgressIndicatorUtils
import com.intellij.openapi.progress.util.ReadTask
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.MessageType
import com.intellij.openapi.ui.popup.Balloon
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.openapi.wm.WindowManager
import com.intellij.ui.awt.RelativePoint
import com.intellij.util.TimeoutUtil
import java.awt.datatransfer.StringSelection
import java.net.URI
import java.time.Duration

fun copyToClipboard(project: Project?, text: String, warn: Boolean = false) {
    CopyPasteManager.getInstance().setContents(StringSelection(text))
    val messageType = if (warn) MessageType.WARNING else MessageType.INFO
    showStatusBarPopupMessage(project, messageType, text + " has been copied")
}

fun openUriInBrowser(project: Project?, uri: URI, warn: Boolean = false) {
    val messageType = if (warn) MessageType.WARNING else MessageType.INFO
    showStatusBarPopupMessage(project, messageType, uri.toString() + " is now being opened in browser")

    val delay = if (warn) Duration.ofSeconds(2) else Duration.ZERO
    delayAction(delay) { BrowserUtil.browse(uri.toASCIIString()) }
}

fun showStatusBarPopupMessage(project: Project?, messageType: MessageType, message: String) {
    ApplicationManager.getApplication().invokeLater {
        WindowManager.getInstance().getStatusBar(project)?.let { statusBar ->
            JBPopupFactory.getInstance()
                    .createHtmlTextBalloonBuilder(message, messageType, null)
                    .setFadeoutTime(5000)
                    .createBalloon()
                    .show(RelativePoint.getCenterOf(statusBar.getComponent()),
                            Balloon.Position.atRight)
        }
    }
}

private fun delayAction(delay: Duration, action: () -> Unit) {
    ProgressIndicatorUtils.scheduleWithWriteActionPriority(object : ReadTask() {
        override fun performInReadAction(indicator: ProgressIndicator): Continuation? {
            TimeoutUtil.sleep(delay.toMillis())
            return Continuation(action)
        }

        override fun onCanceled(indicator: ProgressIndicator) {
            ProgressIndicatorUtils.scheduleWithWriteActionPriority(this);
        }
    })
}
