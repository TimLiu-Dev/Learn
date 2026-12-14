// Figure 8 of the Raft paper on a hand-driven cluster of five servers: no timers, no random delays.
// Every election and every AppendEntries happens because the script below says so, in the paper's order.

data class Entry(val term: Int, val cmd: String)

class Server(val name: String) {
    var term = 1
    var votedFor: String? = null
    val log = mutableListOf(Entry(1, "x=1"))      // index 1 is committed everywhere before the story starts
    var commitIndex = 1
    val applied = mutableListOf("x=1")
    fun termAt(i: Int) = if (i == 0) 0 else log[i - 1].term
    fun apply() { while (applied.size < commitIndex) applied += log[applied.size].cmd }
    fun adopt(t: Int) { if (t > term) { term = t; votedFor = null } }
}

class Cluster(private val countOldTerms: Boolean) {
    val s = List(5) { Server("S${it + 1}") }
    private var leader: Server? = null
    private val matchIndex = IntArray(5)

    /** The candidate starts a new term and asks the listed voters (the others are down or unreachable). */
    fun elect(c: Int, voters: List<Int>) {
        val cand = s[c]
        cand.term++; cand.votedFor = cand.name
        val yes = mutableListOf(cand.name)
        for (v in voters.map { s[it] }) {
            v.adopt(cand.term)
            val upToDate = cand.termAt(cand.log.size) > v.termAt(v.log.size) ||
                (cand.termAt(cand.log.size) == v.termAt(v.log.size) && cand.log.size >= v.log.size)
            if (v.votedFor == null && upToDate) { v.votedFor = cand.name; yes += v.name }
        }
        if (yes.size >= 3) {
            leader = cand; matchIndex.fill(0); matchIndex[c] = cand.log.size
            println("  ${cand.name} wins term ${cand.term} with votes from ${yes.sorted().joinToString(", ")}")
        } else println("  ${cand.name} loses term ${cand.term}: only ${yes.sorted().joinToString(", ")} vote for it")
    }

    fun append(cmd: String) {
        val l = leader!!
        l.log += Entry(l.term, cmd)
        matchIndex[s.indexOf(l)] = l.log.size
        println("  ${l.name} appends $cmd at index ${l.log.size} in term ${l.term}")
    }

    /** AppendEntries from the leader to server f until it holds the leader's log up to index upTo. */
    fun replicate(f: Int, upTo: Int) {
        val l = leader!!
        val fo = s[f]
        var next = upTo + 1
        while (true) {
            val prev = next - 1
            fo.adopt(l.term)
            if (prev <= fo.log.size && fo.termAt(prev) == l.termAt(prev)) {
                for (i in prev + 1..upTo) {
                    if (i <= fo.log.size && fo.termAt(i) != l.termAt(i)) {
                        println("  ${fo.name} overwrites index $i: ${fo.log[i - 1].cmd} (term ${fo.termAt(i)}) is gone")
                        while (fo.log.size >= i) fo.log.removeAt(fo.log.size - 1)
                    }
                    if (i > fo.log.size) fo.log += l.log[i - 1]
                }
                fo.commitIndex = maxOf(fo.commitIndex, minOf(l.commitIndex, upTo)); fo.apply()
                matchIndex[f] = maxOf(matchIndex[f], upTo)
                break
            }
            next--                                       // refused: back up one entry and try again
        }
        val sorted = matchIndex.sortedDescending()
        val n = sorted[2]                                // stored on at least 3 of the 5 servers
        if (n > l.commitIndex && (countOldTerms || l.termAt(n) == l.term)) {
            l.commitIndex = n; l.apply()
            println("  ${l.name} commits up to index $n (${l.log[n - 1].cmd}, term ${l.termAt(n)}) and applies it")
        }
    }

    fun show() {
        for (x in s) println("  %s log %-7s applied %s".format(x.name,
            x.log.joinToString(" ") { "${it.term}" }, x.applied.joinToString(", ")))
        for (i in 1..s.maxOf { it.applied.size }) {
            val at = s.filter { it.applied.size >= i }.map { it.applied[i - 1] }.toSet()
            if (at.size > 1) println("  STATE MACHINE SAFETY VIOLATED at index $i: $at")
        }
    }
}

fun story(title: String, countOldTerms: Boolean, ending: String) {
    println("== $title")
    val c = Cluster(countOldTerms)
    println("(a) S1 leads term 2 and copies x=2 to S2 only")
    c.elect(0, listOf(1, 2, 3, 4)); c.append("x=2"); c.replicate(1, 2)
    println("(b) S1 crashes; S5 wins with S3 and S4 and takes x=3")
    c.elect(4, listOf(2, 3)); c.append("x=3")
    println("(c) S5 crashes; S1 restarts, wins with S2 and S3, sends index 2 to S2 and S3, takes x=4")
    c.elect(0, listOf(1, 2)); c.elect(0, listOf(1, 2)); c.replicate(1, 2); c.replicate(2, 2); c.append("x=4")
    if (ending == "d") {
        println("(d) S1 crashes; S5 restarts and asks S2, S3, S4")
        c.elect(4, listOf(1, 2, 3)); c.elect(4, listOf(1, 2, 3))
        for (f in 1..3) c.replicate(f, 2)
        c.append("x=5"); for (f in 1..3) c.replicate(f, 3)
        for (f in 1..3) c.replicate(f, 3)            // a heartbeat round tells the followers the commit index
    } else {
        println("(e) S1 copies x=4 to S2 and S3 first, then crashes; S5 restarts and asks S2, S3, S4")
        c.replicate(1, 3); c.replicate(2, 3)
        c.elect(4, listOf(1, 2, 3)); c.elect(4, listOf(1, 2, 3))
    }
    c.show()
    println()
}

fun main() {
    story("Commit by counting copies of ANY term (unsafe)", countOldTerms = true, ending = "d")
    story("Commit by counting copies of the CURRENT term only (Raft)", countOldTerms = false, ending = "d")
    story("Raft, when S1 gets x=4 onto a majority before crashing", countOldTerms = false, ending = "e")
}
