package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.BitbucketRepository
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer

@Service
class PipelinesMonitorService(private val project: Project) {
    private val loaders: Map<BitbucketRepository.Cloud, RepositoryPipelinesMonitor> = mutableMapOf()

    // TODO add class for UUID-defined repo
    // use them here

    fun getPipelinesLoader(repository: BitbucketRepository.Cloud): RepositoryPipelinesMonitor =
        loaders.getOrElse(repository) {
            DefaultRepositoryPipelinesMonitor(project, repository)
                .also { Disposer.register(project, it) }
        }
}
