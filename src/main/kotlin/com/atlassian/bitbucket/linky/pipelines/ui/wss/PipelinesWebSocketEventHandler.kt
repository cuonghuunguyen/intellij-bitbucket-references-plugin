package com.atlassian.bitbucket.linky.pipelines.ui.wss

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesWebSocketEvent.PipelineUpdated
import com.atlassian.bitbucket.linky.rest.BitbucketRestClientProvider
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.util.concurrency.AppExecutorUtil
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.TimeUnit

fun interface PipelinesWebSocketEventHandler {
    fun handleEvent(event: PipelinesWebSocketEvent)
}

internal class DefaultPipelinesWebSocketEventHandler(
    private val project: Project,
) : PipelinesWebSocketEventHandler {
    private val log = logger()

    private val debounceMap = CopyOnWriteArraySet<PipelinesWebSocketEvent>()

    override fun handleEvent(event: PipelinesWebSocketEvent) {
        if (debounceMap.add(event)) {
            AppExecutorUtil.getAppScheduledExecutorService()
                .schedule(
                    {
                        debounceMap.remove(event)

                        when (event) {
                            is PipelineUpdated -> onPipelineUpdated(event)
                        }
                    },
                    2,
                    TimeUnit.SECONDS,
                )
        } else {
            log.debug("Debounced Pipelines WSS event: $event")
        }
    }

    private fun onPipelineUpdated(event: PipelineUpdated) {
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
