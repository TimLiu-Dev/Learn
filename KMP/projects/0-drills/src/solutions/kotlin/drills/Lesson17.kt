package drills

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface FeedEvent {
    @Serializable @SerialName("note_added")
    data class NoteAdded(val id: String, val title: String = "Untitled") : FeedEvent

    @Serializable @SerialName("note_done")
    data class NoteDone(val id: String) : FeedEvent

    @Serializable
    data object Unknown : FeedEvent
}

private val feedJson = Json {
    ignoreUnknownKeys = true
    serializersModule = SerializersModule {
        polymorphic(FeedEvent::class) { defaultDeserializer { FeedEvent.Unknown.serializer() } }
    }
}

// Decode the array first, then each element, so one bad event cannot take down the rest.
fun parseFeed(json: String): List<FeedEvent> =
    feedJson.decodeFromString<List<JsonElement>>(json).mapNotNull { element ->
        try {
            feedJson.decodeFromJsonElement(FeedEvent.serializer(), element)
        } catch (e: SerializationException) {
            null
        }
    }
