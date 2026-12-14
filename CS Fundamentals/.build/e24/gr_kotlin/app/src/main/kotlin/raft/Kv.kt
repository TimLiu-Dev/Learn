package raft

/** A client command. seq > 0 means it comes from a client session; seq = 0 is internal (the leader's no-op). */
data class Command(val client: Int, val seq: Int, val op: String) {
    override fun toString() = if (seq == 0) op else "c$client#$seq $op"
}

/** The replicated state machine: a key-value store that remembers each client's last serial number (§8). */
class Kv(private val dedup: Boolean = true) {
    val data = sortedMapOf<String, Long>()
    private val sessions = mutableMapOf<Int, Pair<Int, String>>()   // client -> (last seq applied, its result)

    fun apply(cmd: Command): String {
        if (cmd.op == "noop") return ""
        if (dedup && cmd.seq > 0) {
            val last = sessions[cmd.client]
            if (last != null && cmd.seq <= last.first) return last.second   // already executed: answer, don't redo
        }
        val (verb, key, arg) = cmd.op.split(" ")
        val result = when (verb) {
            "put" -> { data[key] = arg.toLong(); "ok" }
            "add" -> { val v = (data[key] ?: 0L) + arg.toLong(); data[key] = v; v.toString() }
            else -> error("unknown op ${cmd.op}")
        }
        if (cmd.seq > 0) sessions[cmd.client] = cmd.seq to result
        return result
    }
}
