package dev.pulse.realtime

import dev.pulse.model.*
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.send
import kotlin.test.*
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.io.IOException

class WebSocketTransportTest {
    @Test fun reads_messages_from_a_real_socket() = runBlocking {
        val server = embeddedServer(CIO, port = 0) {
            install(io.ktor.server.websocket.WebSockets)
            routing {
                webSocket("/feed") {
                    send("""{"type":"snapshot","seq":1,"incidents":[{"id":"db","title":"Slow","severity":"HIGH","status":"OPEN","newField":1}]}""")
                    send("""{"type":"poll","seq":1}""") // from a newer server
                    send("""{"type":"heartbeat","seq":1}""")
                }
            }
        }.start()
        val client = HttpClient { install(WebSockets) }
        try {
            val port = server.engine.resolvedConnectors().first().port
            assertEquals(
                listOf(
                    FeedMessage.Snapshot(1, listOf(Incident("db", "Slow", Severity.HIGH, IncidentStatus.OPEN))),
                    FeedMessage.Heartbeat(1),
                ),
                WebSocketTransport(client, "ws://localhost:$port/feed").connect().toList(),
            )
            assertFailsWith<IOException>("A refused connection must be retried, not crash") {
                WebSocketTransport(client, "ws://localhost:$port/nothing-here").connect().toList()
            }
        } finally { client.close(); server.stop(0, 0) }
        Unit
    }
}
