package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.LinkyBundle
import com.atlassian.bitbucket.linky.icons.BitbucketLinkyIcons
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.RegisterToolWindowTask
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowAnchor
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.content.ContentFactory
import javax.swing.JLabel

class PipelinesToolWindowFactory : ToolWindowFactory {
    companion object {
        const val PIPELINES_TOOL_WINDOW_ID = "BitbucketPipelines"
    }

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        toolWindow.contentManager.addContent(
            ContentFactory.SERVICE.getInstance()
                .createContent(JLabel("Pipelines"), "Pipelines", true)
                .apply {
                    isCloseable = false
                }
        )
    }
}

fun ToolWindowManager.createPipelinesToolWindow() =
    registerToolWindow(
        RegisterToolWindowTask(
            id = PipelinesToolWindowFactory.PIPELINES_TOOL_WINDOW_ID,
            anchor = ToolWindowAnchor.BOTTOM,
            canCloseContent = true,
            contentFactory = PipelinesToolWindowFactory(),
            icon = BitbucketLinkyIcons.Bitbucket,
            shouldBeAvailable = false,
            stripeTitle = LinkyBundle.getLazyMessage("toolwindow.pipelines.name")
        )
    )
