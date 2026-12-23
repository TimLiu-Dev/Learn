package dev.pulse.realtime

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json

/** The real transport. The client must have Ktor's WebSockets plugin installed. */
public class WebSocketTransport(private val client: HttpClient, private val url: String) : FeedTransport {
    private val json = Json { ignoreUnknownKeys = true }

    override fun connect(): Flow<FeedMessage> = flow {
        client.webSocket(url) {
            for (frame in incoming) {
                if (frame is Frame.Text) emit(json.decodeFromString<FeedMessage>(frame.readText()))
            }
        }
    }
}
