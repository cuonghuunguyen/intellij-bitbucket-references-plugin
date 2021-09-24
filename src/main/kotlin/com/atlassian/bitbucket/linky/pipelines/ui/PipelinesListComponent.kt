package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.pipelines.ui.wss.EventType
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventListener
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventProducer
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.cloud.Pipeline
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.ide.DataManager
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.ui.CollectionListModel
import com.intellij.ui.ListSpeedSearch
import com.intellij.ui.ListUtil
import com.intellij.ui.ScrollPaneFactory
import com.intellij.ui.ScrollingUtil
import com.intellij.ui.components.JBList
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.ListUiUtil
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.ListCellRenderer
import javax.swing.ListSelectionModel

object PipelinesListComponent {

    fun create(project: Project, repository: RepositoryId.Uuids): JComponent {
        val listModel = CollectionListModel<Pipeline>(emptyList())
        loadPipelines(project, repository, listModel)

        val list = JBList(listModel).apply {
            cellRenderer =
                ListCellRenderer { _, value, _, _, _ ->
                    JLabel("${value.buildNumber}: ${value.status}")
                }

            selectionModel.selectionMode = ListSelectionModel.SINGLE_SELECTION
        }.also {
            ScrollingUtil.installActions(it)
            ListUtil.installAutoSelectOnMouseMove(it)
            ListUiUtil.Selection.installSelectionOnFocus(it)
            ListUiUtil.Selection.installSelectionOnRightClick(it)
            DataManager.registerDataProvider(it) { dataId ->
                if (PipelinesActionKeys.SELECTED_PIPELINE.`is`(dataId)) it.selectedValue else null
            }
//            val groupId = "Github.PullRequest.ToolWindow.List.Popup"
//            PopupHandler.installSelectionListPopup(it, actionManager.getAction(groupId) as ActionGroup, groupId)
//            val shortcuts = CompositeShortcutSet(CommonShortcuts.ENTER, CommonShortcuts.DOUBLE_CLICK_1)
//            EmptyAction.registerWithShortcutSet("Github.PullRequest.Show", shortcuts, it)
            ListSpeedSearch(it) { item -> item.buildNumber.toString() }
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
