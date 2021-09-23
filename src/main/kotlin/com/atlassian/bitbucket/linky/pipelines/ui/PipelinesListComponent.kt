package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.pipelines.ui.wss.EventType
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventListener
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventProducer
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.cloud.Pipeline
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.ui.CollectionListModel
import com.intellij.ui.ScrollPaneFactory
import com.intellij.ui.components.JBList
import com.intellij.util.ui.JBUI
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.ListCellRenderer

object PipelinesListComponent {

    fun create(project: Project, repository: RepositoryId.Uuids): JComponent {
        val listModel = CollectionListModel<Pipeline>(emptyList())
        loadPipelines(project, repository, listModel)

        val list = JBList(listModel).apply {
            cellRenderer =
                ListCellRenderer { _, value, _, _, _ ->
                    JLabel("${value.buildNumber}: ${value.status}")
                }
        }
        val scrollPane = ScrollPaneFactory.createScrollPane(list, true)
        return JBUI.Panels.simplePanel(scrollPane)
    }

    private fun loadPipelines(
        project: Project,
        repo: RepositoryId.Uuids,
        listModel: CollectionListModel<Pipeline>,
    ) {
        project.messageBus.connect(project)
            .subscribe(
                PipelinesEventListener.topic,
                object : PipelinesEventListener {
                    override fun pipelineUpdated(repository: RepositoryId.Uuids, pipeline: Pipeline) {
                        if (repo == repository) {
                            ApplicationManager.getApplication().invokeLater {
                                listModel.addOrUpdate(pipeline)
                            }
                        }
                    }
                }
            )

        project.service<PipelinesEventProducer>()
            .subscribe(EventType.PIPELINE_UPDATED, repo)

        project.service<BitbucketRestClientProvider>()
            .bitbucketCloudRestClient(message("pipelines.authentication.required.label"))
            .thenCompose {
                it?.repository(repo)
                    ?.pipelines()
                    ?.page()
            }
            .thenAccept { page ->
                ApplicationManager.getApplication().invokeLater {
                    page?.items?.forEach { listModel.addOrUpdate(it) }
                }
            }
    }

    private fun CollectionListModel<Pipeline>.addOrUpdate(pipeline: Pipeline) {
        val equalIdx = items.indexOfFirst { it.uuid == pipeline.uuid }
        if (equalIdx >= 0) {
            setElementAt(pipeline, equalIdx)
        } else {
            val olderIdx = items.indexOfFirst { it.buildNumber < pipeline.buildNumber }
            if (olderIdx >= 0) {
                add(olderIdx, pipeline)
            } else {
                add(pipeline)
            }
        }
    }
}
