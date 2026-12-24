package dev.pulse.realtime

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSocketException
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The real transport. The client must have Ktor's WebSockets plugin installed. */
public class WebSocketTransport(private val client: HttpClient, private val url: String) : FeedTransport {
    private val json = Json { ignoreUnknownKeys = true }

    override fun connect(): Flow<FeedMessage> = flow {
        try {
            client.webSocket(url) {
                for (frame in incoming) if (frame is Frame.Text) decode(frame.readText())?.let { emit(it) }
            }
        } catch (e: WebSocketException) {
            throw IOException("The server refused the connection", e) // a 401 or 503 instead of a socket
        }
    }

    // A newer server may send something this version does not know. Skip it. If it was a change,
    // the next message shows a gap and the feed asks for a new list.
    private fun decode(text: String): FeedMessage? =
        try { json.decodeFromString<FeedMessage>(text) } catch (e: SerializationException) { null }
}
