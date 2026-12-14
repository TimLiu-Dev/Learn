// Client requests, redirects and retries, and why the state machine must remember serial numbers (§8).

data class Command(val client: Int, val seq: Int, val op: String) {
    override fun toString() = "c$client#$seq $op"
}

/** The replicated state machine: a key-value store that remembers each client's last serial number. */
class Kv(private val dedup: Boolean) {
    val data = sortedMapOf<String, Long>()
    private val sessions = mutableMapOf<Int, Pair<Int, String>>()   // client -> (last seq applied, its result)

    fun apply(cmd: Command): String {
        if (dedup) {
            val last = sessions[cmd.client]
            if (last != null && cmd.seq <= last.first) return last.second   // already executed: answer, don't redo
        }
        val (verb, key, arg) = cmd.op.split(" ")
        val result = when (verb) {
            "put" -> { data[key] = arg.toLong(); "ok" }
            "add" -> { val v = (data[key] ?: 0L) + arg.toLong(); data[key] = v; v.toString() }
            else -> error("unknown op ${cmd.op}")
        }
        sessions[cmd.client] = cmd.seq to result
        return result
    }
}

sealed interface Answer
data class NotLeader(val hint: String?) : Answer
data class Appended(val index: Int) : Answer

class Server(val name: String, var leader: String?) {
    fun handle(cmd: Command, log: MutableList<Command>): Answer =
        if (leader != name) NotLeader(leader) else { log += cmd; Appended(log.size) }
}

fun main() {
    val log = mutableListOf<Command>()                    // the committed log, as every server will see it
    val n1 = Server("n1", leader = "n2")
    val n2 = Server("n2", leader = "n2")
    val n3 = Server("n3", leader = "n2")
    val deposit = Command(7, 1, "add balance 100")

    println("client -> n1: $deposit = ${n1.handle(deposit, log)}")
    println("client -> n2: $deposit = ${n2.handle(deposit, log)}; committed, applied ... then n2 crashes before replying")
    for (s in listOf(n1, n3)) s.leader = "n3"             // n3 wins the next election
    println("client times out, retries the SAME command at n3: = ${n3.handle(deposit, log)}")
    val withdraw = Command(7, 2, "add balance -30")
    println("client -> n3: $withdraw = ${n3.handle(withdraw, log)}")
    println("committed log: $log")

    for (dedup in listOf(false, true)) {
        val kv = Kv(dedup)
        val results = log.map { kv.apply(it) }
        println("${if (dedup) "with sessions:   " else "without sessions:"} results $results, balance ${kv.data["balance"]}")
    }
}
