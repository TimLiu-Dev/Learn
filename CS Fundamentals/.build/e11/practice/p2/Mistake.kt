data class ToolCall(val id: String, val name: String, val args: Map<String, String>)
data class Msg(val role: String, val content: String, val callId: String? = null)

sealed interface Reply
data class Answer(val text: String) : Reply
data class Calls(val calls: List<ToolCall>) : Reply

fun interface Model { fun reply(history: List<Msg>): Reply }

// Bounded, but trusts the model: an unknown tool or bad arguments crash the whole request.
fun runAgent(model: Model, tools: Map<String, (Map<String, String>) -> String>, question: String, maxSteps: Int): String {
    val history = mutableListOf(Msg("user", question))
    repeat(maxSteps) {
        when (val reply = model.reply(history)) {
            is Answer -> return reply.text
            is Calls -> for (call in reply.calls) history += Msg("tool", tools.getValue(call.name)(call.args), call.id)
        }
    }
    return "STOPPED after $maxSteps steps"
}
