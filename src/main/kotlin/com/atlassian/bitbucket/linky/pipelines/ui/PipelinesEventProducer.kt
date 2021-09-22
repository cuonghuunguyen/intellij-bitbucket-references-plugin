package com.atlassian.bitbucket.linky.pipelines.ui

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesEventListener
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesWebSocketClient
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesWebSocketEvent
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesWebSocketEvent.PipelineUpdated
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesWebSocketEventHandler
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import java.util.UUID

@Service
internal class PipelinesEventProducer(project: Project) {
    private val log = logger()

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

private class DefaultPipelinesWebSocketEventHandler(
    private val project: Project,
) : PipelinesWebSocketEventHandler {
    override fun handleEvent(event: PipelinesWebSocketEvent) {
        when (event) {
            is PipelineUpdated -> onPipelineUpdated(event)
        }
    }

    private fun onPipelineUpdated(event: PipelineUpdated) {
        // TODO add debouncer
        project.service<BitbucketRestClientProvider>()
            .bitbucketCloudRestClient(message("pipelines.authentication.required.label"))
            .thenCompose {
                it?.repository(event.repository)
                    ?.pipeline(event.pipeline)
                    ?.fetch()
            }.thenAccept { pipeline ->
                if (pipeline != null) {
                    project.messageBus
                        .syncPublisher(PipelinesEventListener.topic)
                        .pipelineUpdated(event.repository, pipeline)
                }
            }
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
