import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.Message
import ondevice.Decision
import ondevice.ProposedCall
import ondevice.ToolFirewall

/**
 * Firewall names must be snake_case: LiteRT-LM renames searchNotes to search_notes.
 * sendMessage blocks, so call this on Dispatchers.IO.
 * The end of the answer lists every tool that did not run. The model itself is not honest about this.
 */
suspend fun runAgent(
    chat: Conversation,
    question: String,
    firewall: ToolFirewall,
    untrustedTextInPrompt: Boolean,
    askUser: suspend (ProposedCall) -> Boolean,
    execute: suspend (ProposedCall) -> String,
): String {
    val notRun = mutableSetOf<String>()
    fun refuse(call: ProposedCall, reason: String): String {
        notRun += call.name
        return "Error: the tool did not run and there is no result. Reason: $reason"
    }
    fun finish(text: String) =
        if (notRun.isEmpty()) text else "$text\n\nNot done: ${notRun.joinToString()}".trim()

    var reply = chat.sendMessage(question)
    repeat(5) {
        if (reply.toolCalls.isEmpty()) return finish(reply.plainText())
        val results = reply.toolCalls.map { raw ->
            val call = ProposedCall(raw.name, raw.arguments.mapValues { it.value?.toString().orEmpty() })
            val result = when (val decision = firewall.check(call, untrustedTextInPrompt)) {
                Decision.Run -> execute(call)
                Decision.AskUser -> if (askUser(call)) execute(call) else refuse(call, "the user said no")
                is Decision.Reject -> refuse(call, decision.reason)
            }
            Content.ToolResponse(raw.name, result)
        }
        reply = chat.sendMessage(Message.tool(Contents.of(results)))
    }
    return finish(if (reply.toolCalls.isEmpty()) reply.plainText() else "Stopped: too many steps")
}

private fun Message.plainText(): String =
    contents.contents.filterIsInstance<Content.Text>().joinToString("") { it.text }
