data class ToolCall(val id: String, val name: String, val args: Map<String, String>)
data class Msg(val role: String, val content: String, val callId: String? = null)

sealed interface Reply
data class Answer(val text: String) : Reply
data class Calls(val calls: List<ToolCall>) : Reply

fun interface Model { fun reply(history: List<Msg>): Reply }

fun runAgent(model: Model, tools: Map<String, (Map<String, String>) -> String>, question: String, maxSteps: Int): String {
    TODO("loop at most maxSteps times: ask the model, run the tools it asks for, append tool messages")
}
