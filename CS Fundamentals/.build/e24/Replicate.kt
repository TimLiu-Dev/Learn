// Figure 7 of the Raft paper, replayed in lock-step: the new leader of term 8 brings each follower's log
// in line with its own, using only AppendEntries. A log is just its entries' terms: log[i - 1] is index i.

data class Append(val prevIndex: Int, val prevTerm: Int, val entries: List<Int>)
data class Reply(val success: Boolean, val matchIndex: Int, val conflictTerm: Int, val conflictIndex: Int)

fun termAt(log: List<Int>, index: Int) = if (index == 0) 0 else log[index - 1]

/** The follower: Figure 2's AppendEntries receiver, rules 2-4. On a refusal it adds the §5.3 hint. */
fun receive(log: MutableList<Int>, req: Append): Reply {
    if (req.prevIndex > log.size) return Reply(false, 0, 0, log.size + 1)          // too short: "start after my end"
    if (termAt(log, req.prevIndex) != req.prevTerm) {
        val conflictTerm = termAt(log, req.prevIndex)
        var first = req.prevIndex
        while (first > 1 && termAt(log, first - 1) == conflictTerm) first--          // first index I hold for that term
        return Reply(false, 0, conflictTerm, first)
    }
    var index = req.prevIndex
    for (term in req.entries) {
        index++
        if (index <= log.size && log[index - 1] != term)                              // conflict: delete it and all after
            while (log.size >= index) log.removeAt(log.size - 1)
        if (index > log.size) log += term
    }
    return Reply(true, req.prevIndex + req.entries.size, 0, 0)
}

/** The leader, for one follower: returns how many AppendEntries it took until one succeeded. */
fun sync(leader: List<Int>, follower: MutableList<Int>, hint: Boolean, trace: Boolean): Int {
    var nextIndex = 11                  // "the index just after the last one in its log (11 in Figure 7)"
    var rpcs = 0
    while (true) {
        val prev = nextIndex - 1
        val reply = receive(follower, Append(prev, termAt(leader, prev), leader.subList(prev, leader.size).toList()))
        rpcs++
        if (trace) println("  prevIndex=%-2d prevTerm=%d  %s".format(prev, termAt(leader, prev),
            if (reply.success) "accepted, matchIndex=${reply.matchIndex}"
            else "refused (conflictTerm=${reply.conflictTerm}, conflictIndex=${reply.conflictIndex})"))
        if (reply.success) return rpcs
        nextIndex = if (hint) reply.conflictIndex else nextIndex - 1
    }
}

fun main() {
    val leader = listOf(1, 1, 1, 4, 4, 5, 5, 6, 6, 6) + 8       // a client command arrived: index 11, term 8
    val followers = mapOf(
        "a" to listOf(1, 1, 1, 4, 4, 5, 5, 6, 6),
        "b" to listOf(1, 1, 1, 4),
        "c" to listOf(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 6),
        "d" to listOf(1, 1, 1, 4, 4, 5, 5, 6, 6, 6, 7, 7),
        "e" to listOf(1, 1, 1, 4, 4, 4, 4),
        "f" to listOf(1, 1, 1, 2, 2, 2, 3, 3, 3, 3, 3),
    )
    println("leader    ${leader.joinToString(" ")}")
    println("(f) backing up one entry per refusal:")
    sync(leader, followers.getValue("f").toMutableList(), hint = false, trace = true)
    println("(f) with the conflict hint:")
    sync(leader, followers.getValue("f").toMutableList(), hint = true, trace = true)
    println()
    println("%-9s %-26s %-6s %-5s %s".format("follower", "before", "naive", "hint", "after"))
    var naive = 0
    var hinted = 0
    for ((name, log) in followers) {
        val a = log.toMutableList()
        val b = log.toMutableList()
        val n = sync(leader, a, hint = false, trace = false)
        val h = sync(leader, b, hint = true, trace = false)
        check(a == leader && b == leader)
        naive += n; hinted += h
        println("%-9s %-26s %-6d %-5d %s".format("($name)", log.joinToString(" "), n, h, a.joinToString(" ")))
    }
    println("%-9s %-26s %-6d %-5d".format("total", "", naive, hinted))
}
