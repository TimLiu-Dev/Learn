package ondevice

enum class Role { SYSTEM, USER, MODEL }

data class ChatMessage(val role: Role, val text: String, val tokens: Int)

/**
 * Lesson L07. Shortens a chat so that it fits in [maxTokens].
 *
 * - Always keep the system messages at the start.
 * - Keep the newest turns. A turn is a user message plus the model replies after it.
 * - Never keep half a turn: a reply without its question confuses the model.
 * - Stop at the first turn that does not fit. Do not skip it and keep an older one.
 * - If even the newest turn does not fit, throw IllegalArgumentException. An empty prompt helps nobody.
 */
fun trimHistory(messages: List<ChatMessage>, maxTokens: Int): List<ChatMessage> =
    TODO("Lesson L07")
