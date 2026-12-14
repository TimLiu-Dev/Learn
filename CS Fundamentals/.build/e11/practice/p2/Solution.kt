data class ToolCall(val id: String, val name: String, val args: Map<String, String>)
data class Msg(val role: String, val content: String, val callId: String? = null)

sealed interface Reply
data class Answer(val text: String) : Reply
data class Calls(val calls: List<ToolCall>) : Reply

fun interface Model { fun reply(history: List<Msg>): Reply }

fun runAgent(model: Model, tools: Map<String, (Map<String, String>) -> String>, question: String, maxSteps: Int): String {
    val history = mutableListOf(Msg("user", question))
    repeat(maxSteps) {
        when (val reply = model.reply(history)) {
            is Answer -> return reply.text
            is Calls -> for (call in reply.calls) {
                val tool = tools[call.name]                       // only tools we registered
                val result = if (tool == null) "ERROR: unknown tool ${call.name}"
                             else try { tool(call.args) } catch (e: IllegalArgumentException) { "ERROR: ${e.message}" }
                history += Msg("tool", result, call.id)
            }
        }
    }
    return "STOPPED after $maxSteps steps"
}
