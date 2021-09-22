package com.atlassian.bitbucket.linky.pipelines.ui.wss

import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import java.util.UUID

@Service
internal class PipelinesEventProducer(project: Project) {
    private val eventHandler = DefaultPipelinesWebSocketEventHandler(project)
    private val wssClient = PipelinesWebSocketClient(project, eventHandler)

    fun subscribe(
        event: EventType,
        repository: RepositoryId.Uuids,
        pipelineUuid: UUID? = null,
    ) {
        wssClient.subscribe(Subscription(event, repository.repositoryUuid, pipelineUuid))
    }

    fun unsubscribe(subscription: Subscription) {
        wssClient.unsubscribe(subscription)
    }
}

internal data class Subscription(
    val event: EventType,
    val repositoryUuid: UUID,
    val pipelineUuid: UUID? = null,
)

enum class EventType {
    PIPELINE_UPDATED,
}
