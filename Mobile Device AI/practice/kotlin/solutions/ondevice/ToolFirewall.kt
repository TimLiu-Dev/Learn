package ondevice

enum class Risk { READ_ONLY, NEEDS_CONFIRMATION, BLOCKED }

data class ToolSpec(val required: Set<String>, val risk: Risk, val optional: Set<String> = emptySet())

data class ProposedCall(val name: String, val args: Map<String, String>)

sealed interface Decision {
    data object Run : Decision
    data object AskUser : Decision
    data class Reject(val reason: String) : Decision
}

class ToolFirewall(private val tools: Map<String, ToolSpec>) {
    fun check(call: ProposedCall, untrustedTextInPrompt: Boolean): Decision {
        val spec = tools[call.name] ?: return Decision.Reject("unknown tool")
        if (spec.risk == Risk.BLOCKED) return Decision.Reject("blocked tool")
        if (spec.required.any { call.args[it].isNullOrBlank() }) return Decision.Reject("missing argument")
        if (call.args.keys.any { it !in spec.required && it !in spec.optional }) {
            return Decision.Reject("unexpected argument")
        }
        return if (spec.risk == Risk.READ_ONLY && !untrustedTextInPrompt) Decision.Run else Decision.AskUser
    }
}
