package ondevice

enum class Role { SYSTEM, USER, MODEL }

data class ChatMessage(val role: Role, val text: String, val tokens: Int)

fun trimHistory(messages: List<ChatMessage>, maxTokens: Int): List<ChatMessage> {
    val system = messages.takeWhile { it.role == Role.SYSTEM }
    val turns = mutableListOf<MutableList<ChatMessage>>()
    for (message in messages.drop(system.size)) {
        if (message.role == Role.USER || turns.isEmpty()) turns += mutableListOf(message)
        else turns.last() += message
    }
    var budget = maxTokens - system.sumOf { it.tokens }
    val kept = turns.reversed().takeWhile { turn ->
        budget -= turn.sumOf { it.tokens }
        budget >= 0
    }
    require(turns.isEmpty() || kept.isNotEmpty()) { "the newest message is too long" }
    return system + kept.reversed().flatten()
}
