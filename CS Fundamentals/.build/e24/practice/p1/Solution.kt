data class Entry(val term: Int, val cmd: String)

// What the leader sends. Index i lives at log[i - 1]; prevIndex = 0 means "before the first entry".
data class Append(val term: Int, val prevIndex: Int, val prevTerm: Int, val entries: List<Entry>, val leaderCommit: Int)

data class Reply(val term: Int, val success: Boolean, val matchIndex: Int)

class Follower(var term: Int, val log: MutableList<Entry> = mutableListOf(), var commitIndex: Int = 0) {
    fun termAt(index: Int) = if (index == 0) 0 else log[index - 1].term

    fun receive(req: Append): Reply {
        if (req.term < term) return Reply(term, false, 0)                // rule 1: a stale leader
        term = req.term                                                  // a newer term is adopted
        if (req.prevIndex > log.size || termAt(req.prevIndex) != req.prevTerm) return Reply(term, false, 0)
        var index = req.prevIndex
        for (entry in req.entries) {
            index++
            if (index <= log.size && termAt(index) != entry.term)        // rule 3: a conflict
                while (log.size >= index) log.removeAt(log.size - 1)
            if (index > log.size) log += entry                           // rule 4
        }
        val last = req.prevIndex + req.entries.size
        if (req.leaderCommit > commitIndex) commitIndex = maxOf(commitIndex, minOf(req.leaderCommit, last))
        return Reply(term, true, last)
    }
}
