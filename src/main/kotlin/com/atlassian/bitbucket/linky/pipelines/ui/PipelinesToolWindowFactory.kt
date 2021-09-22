package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.pipelines.ui.wss.EventType
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventListener
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventProducer
import com.atlassian.bitbucket.linky.rest.cloud.Pipeline
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import java.util.UUID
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
            .getOwnUser(message("pipelines.authentication.required.label"))
            .thenAccept {
                ApplicationManager.getApplication().invokeLater {
                    label.text = "Pipelines observed by ${it.name}"
                }
            }

        project.messageBus.connect(project)
            .subscribe(
                PipelinesEventListener.topic,
                object : PipelinesEventListener {
                    override fun pipelineUpdated(repository: RepositoryId.Uuids, pipeline: Pipeline) {
                        label.text = "Pipeline updated: ${pipeline.buildNumber}"
                    }
                }
            )

        project.service<PipelinesEventProducer>()
            .subscribe(
                EventType.PIPELINE_UPDATED,
                RepositoryId.Uuids(
                    UUID.fromString("c28ad334-3dd3-48cc-b19b-ee0427cf3754"),
                    UUID.fromString("8e04860d-5238-49aa-992e-12c2bbf657c7"),
                ),
            )
    }
}
