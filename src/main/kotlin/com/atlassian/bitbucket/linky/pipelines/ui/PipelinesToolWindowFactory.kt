package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.LinkyBundle
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import javax.swing.JLabel

class PipelinesToolWindowFactory : ToolWindowFactory {
    companion object {
        const val PIPELINES_TOOL_WINDOW_ID = "BitbucketPipelines"
    }

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val label = JLabel("Pipelines")
        toolWindow.contentManager.addContent(
            ContentFactory.SERVICE.getInstance()
                .createContent(label, "Pipelines", true)
                .apply {
                    isCloseable = false
                }
        )

        project.service<OwnUserProvider>()
            .getOwnUser(LinkyBundle.message("toolwindow.pipelines.authentication.required.label"))
            .thenAccept {
                ApplicationManager.getApplication().invokeLater {
                    label.text = "Pipelines observed by ${it.name}"
                }
            }
        // TODO exception might be thrown here in the future
    }
}
