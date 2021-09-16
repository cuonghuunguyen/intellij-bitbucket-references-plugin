package com.atlassian.bitbucket.linky.pipelines.ui

import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import java.lang.Exception
import java.net.URI

class ExampleClient(serverUri: URI) : WebSocketClient(serverUri) {

    override fun onOpen(handshakedata: ServerHandshake?) {
        println("Opened connection")
        send("""{"type":"SUBSCRIBE","event":"pipeline_updated","criteria":{"repositoryUuid":"{8e04860d-5238-49aa-992e-12c2bbf657c7}"},"requestId":0,"userUuid":"{c28ad334-3dd3-48cc-b19b-ee0427cf3754}"}""")
    }

    override fun onMessage(message: String) {
        println("Got message: $message")
    }

    override fun onClose(code: Int, reason: String?, remote: Boolean) {
        println("Closed connection")
    }

    override fun onError(ex: Exception) {
        println("O-oh, got an error: $ex")
        ex.printStackTrace()
        reconnect()
    }
}

fun main() {
    val client = ExampleClient(URI.create("wss://bitbucketci-ws-service.services.atlassian.com/ws"))
    client.connect()
}
