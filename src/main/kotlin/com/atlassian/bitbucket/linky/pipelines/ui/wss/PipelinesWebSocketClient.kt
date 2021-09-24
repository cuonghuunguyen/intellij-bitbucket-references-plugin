package com.atlassian.bitbucket.linky.pipelines.ui.wss

import com.atlassian.bitbucket.linky.LinkyBundle.message
import com.atlassian.bitbucket.linky.logger
import com.atlassian.bitbucket.linky.pipelines.ui.OwnUserProvider
import com.atlassian.bitbucket.linky.pipelines.ui.wss.PipelinesWebSocketEvent.PipelineUpdated
import com.atlassian.bitbucket.linky.rest.cloud.RepositoryId
import com.atlassian.bitbucket.linky.rest.cloud.parseBitbucketUuid
import com.atlassian.bitbucket.linky.rest.cloud.toBitbucketUuid
import com.google.gson.GsonBuilder
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import java.net.SocketException
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

sealed class PipelinesWebSocketEvent {
    abstract val repository: RepositoryId.Uuids
    abstract val pipeline: UUID

    data class PipelineUpdated(
        override val repository: RepositoryId.Uuids,
        override val pipeline: UUID,
    ) : PipelinesWebSocketEvent()
}

private const val PIPELINES_WSS_URL = "wss://bitbucketci-ws-service.services.atlassian.com/ws"

internal class PipelinesWebSocketClient(
    private val project: Project,
    private val eventHandler: PipelinesWebSocketEventHandler,
) : WebSocketClient(URI.create(PIPELINES_WSS_URL)), Disposable {
    private val log = logger()
    private val gson = GsonBuilder().create()
    private val shouldStayConnected = AtomicBoolean(true)
    private val subscriptions = ConcurrentHashMap<Subscription, Int>()

    private val messageCounter = AtomicInteger(0)

    init {
        Disposer.register(project, this)
        connect()
    }

    fun subscribe(subscription: Subscription) {
        val count = subscriptions.compute(subscription) { _, v -> (v ?: 0).inc() }
        if (count == 1) {
            send(subscription)
        }
    }

    fun unsubscribe(subscription: Subscription) {
        // Do not unsubscribe from WSS because it only supports unsubscribing from all events
        // of the same kind at once. Remove subscription just to not to re-subscribe to events
        // which no one is interested in anymore in case of a reconnection to WS service.
        subscriptions.compute(subscription) { _, v -> v?.dec()?.takeIf { it > 0 } }
    }

    override fun dispose() {
        shouldStayConnected.set(false)
        close()
    }

    override fun onOpen(handshake: ServerHandshake) {
        log.debug("Established connection with Pipelines WSS: ${handshake.httpStatus} (${handshake.httpStatusMessage})")
        // Re-subscribe for events
        subscriptions.keys().asIterator().forEach { send(it) }
    }

    override fun onMessage(message: String) {
        if (message.contains(""""type":"EVENT"""")) {
            val event = gson.fromJson(message, Event::class.java)
            val repository = RepositoryId.Uuids(
                parseBitbucketUuid(event.accountUuid),
                parseBitbucketUuid(event.repositoryUuid),
            )
            val pipeline = parseBitbucketUuid(event.pipelineUuid)
            when (event.event) {
                "PIPELINE_UPDATED" ->
                    eventHandler.handleEvent(PipelineUpdated(repository, pipeline))
                else ->
                    log.warn("Got unsupported event '${event.event}' from Pipelines WSS: $message")
            }
        } else if (message.contains(""""type":"RESPONSE"""")) {
            log.debug("Got Pipelines WSS response: $message")
        } else {
            log.warn("Unknown Pipelines WSS message: $message")
        }
    }

    override fun onClose(code: Int, reason: String, remote: Boolean) {
        log.debug("Closed connection with Pipelines WSS: $code ($reason / ${if (remote) "remote" else "us"})")
        reconnectIfNeeded()
    }

    override fun onError(e: Exception) {
        if (e.cause is SocketException) {
            log.debug("Error observed on connection with Pipelines WSS", e)
        } else {
            log.error("Error observed on connection with Pipelines WSS", e)
        }
        reconnectIfNeeded()
    }

    private fun reconnectIfNeeded() {
        if (shouldStayConnected.get()) {
            ForkJoinPool.commonPool().execute { reconnect() }
        }
    }

    private fun send(subscription: Subscription) {
        project.service<OwnUserProvider>()
            .getOwnUser(message("pipelines.authentication.required.label"))
            .thenAccept { user ->
                val request = Request(
                    "SUBSCRIBE",
                    subscription.event.name,
                    messageCounter.getAndIncrement(),
                    user.uuid.toBitbucketUuid(),
                    Criteria(
                        subscription.repositoryUuid.toBitbucketUuid(),
                        subscription.pipelineUuid?.toBitbucketUuid(),
                    ),
                )
                val message = gson.toJson(request)
                log.debug("Sending Pipelines WSS request: $message")
                send(message)
            }
    }
}

private data class Request(
    val type: String,
    val event: String,
    val requestId: Int,
    val userUuid: String,
    val criteria: Criteria? = null,
)

private data class Criteria(
    val repositoryUuid: String,
    val pipelineUuid: String?,
)

private data class Event(
    val event: String,
    val accountUuid: String,
    val repositoryUuid: String,
    val pipelineUuid: String,
)
