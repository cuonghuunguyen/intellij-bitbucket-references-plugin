package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventListener
import com.atlassian.bitbucket.linky.rest.cloud.Pipeline
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.openapi.project.Project
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

interface RepositoryPipelinesObserver : PipelinesEventListener

interface RepositoryPipelinesListener {
    fun onPipelineUpdate()

    fun onPipelineMonitoringError()
}

internal class DefaultRepositoryPipelinesObserver(
    private val project: Project,
    private val repository: RepositoryId.Uuids,
) : RepositoryPipelinesObserver {
    private val log = logger()
    private val pipelines: Map<UUID, Pipeline> = ConcurrentHashMap()

    override fun pipelineUpdated(repository: RepositoryId.Uuids, pipeline: Pipeline) {
        log.info("Got pipeline updated event: $repository / $pipeline")
    }
}

// wss://bitbucketci-ws-service.services.atlassian.com/ws
// {"type":"SUBSCRIBE","event":"pipeline_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"UNSUBSCRIBE","event":"pipeline_updated","requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}

// {"type":"SUBSCRIBE","event":"environment_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"SUBSCRIBE","event":"pipeline_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}","pipelineUuid":"{91b6765a-aae7-4895-9d5a-bda2ff3d676b}"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"SUBSCRIBE","event":"step_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}","pipelineUuid":"{91b6765a-aae7-4895-9d5a-bda2ff3d676b}"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"SUBSCRIBE","event":"log_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}","pipelineUuid":"{91b6765a-aae7-4895-9d5a-bda2ff3d676b}"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"SUBSCRIBE","event":"report_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}","commitHash":"ca3c14536d5d8039730f6337e996b2d91e48db4d"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"SUBSCRIBE","event":"check_run_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}","commitHash":"ca3c14536d5d8039730f6337e996b2d91e48db4d"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}
// {"type":"SUBSCRIBE","event":"pipeline_updated","requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}"}}
