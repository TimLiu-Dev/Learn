package ondevice

enum class Risk { READ_ONLY, NEEDS_CONFIRMATION, BLOCKED }

data class ToolSpec(val required: Set<String>, val risk: Risk, val optional: Set<String> = emptySet())

/** What the model asked for. Treat it like input from a stranger. */
data class ProposedCall(val name: String, val args: Map<String, String>)

sealed interface Decision {
    data object Run : Decision
    data object AskUser : Decision
    data class Reject(val reason: String) : Decision
}

/**
 * Lesson L16. Decides what happens to a tool call. Check in this order:
 * 1. Unknown tool          -> Reject("unknown tool")
 * 2. Blocked tool          -> Reject("blocked tool")
 * 3. Missing/blank argument-> Reject("missing argument")
 * 4. Argument not in spec  -> Reject("unexpected argument")
 * 5. Read-only tool and no untrusted text (email, web page, document) in the prompt -> Run
 * 6. Everything else       -> AskUser
 */
class ToolFirewall(private val tools: Map<String, ToolSpec>) {
    fun check(call: ProposedCall, untrustedTextInPrompt: Boolean): Decision = TODO("Lesson L16")
}
