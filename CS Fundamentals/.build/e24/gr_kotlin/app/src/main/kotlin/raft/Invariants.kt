package raft

/** Figure 3's safety properties, checked while the simulation runs. Each check records the first few violations. */
class Invariants {
    private val leaders = sortedMapOf<Long, MutableSet<Int>>()   // term -> who became leader in it
    private val committed = sortedMapOf<Int, Entry>()            // index -> the entry a leader committed there
    private val applied = sortedMapOf<Int, Entry>()              // index -> the first entry any node applied there
    val violations = mutableListOf<String>()

    private fun fail(text: String) { if (violations.size < 5) violations += text }

    /** Election Safety, and Leader Completeness: a new leader must hold every entry committed so far. */
    fun onLeader(term: Long, id: Int, log: List<Entry>) {
        val ids = leaders.getOrPut(term) { mutableSetOf() }
        ids += id
        if (ids.size > 1) fail("Election Safety: term $term has leaders ${ids.sorted().map { "n${it + 1}" }}")
        for ((index, entry) in committed) {
            if (index > log.size || log[index - 1] != entry)
                fail("Leader Completeness: n${id + 1}, leader of term $term, lacks committed index $index ($entry)")
        }
    }

    fun onCommit(index: Int, entry: Entry) {
        val first = committed.putIfAbsent(index, entry)
        if (first != null && first != entry) fail("Committed twice: index $index was $first, now $entry")
    }

    /** State Machine Safety: nobody applies a different entry at an index someone already applied. */
    fun onApply(id: Int, index: Int, entry: Entry) {
        val first = applied.putIfAbsent(index, entry)
        if (first != null && first != entry) fail("State Machine Safety: n${id + 1} applied $entry at index $index, another node applied $first")
    }

    /** Log Matching: if two logs hold an entry with the same index and term, they are identical up to there. */
    fun checkLogMatching(logs: List<List<Entry>>) {
        for (a in logs.indices) for (b in a + 1 until logs.size) {
            val x = logs[a]
            val y = logs[b]
            var i = minOf(x.size, y.size)
            while (i > 0 && x[i - 1].term != y[i - 1].term) i--
            if (x.subList(0, i) != y.subList(0, i))
                fail("Log Matching: n${a + 1} and n${b + 1} agree on the term at index $i but differ before it")
        }
    }
}
