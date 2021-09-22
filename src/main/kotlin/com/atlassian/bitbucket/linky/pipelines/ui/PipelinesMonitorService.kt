package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project

@Service
class PipelinesMonitorService(private val project: Project) {
    private val repoMonitors = mutableMapOf<RepositoryId.Uuids, RepositoryPipelinesObserver>()

    fun getPipelinesMonitor(repository: RepositoryId.Uuids): RepositoryPipelinesObserver =
        repoMonitors.getOrPut(repository) {
            DefaultRepositoryPipelinesObserver(project, repository)
        }
}
