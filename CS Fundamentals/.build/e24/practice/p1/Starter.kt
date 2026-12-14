data class Entry(val term: Int, val cmd: String)

// What the leader sends. Index i lives at log[i - 1]; prevIndex = 0 means "before the first entry".
data class Append(val term: Int, val prevIndex: Int, val prevTerm: Int, val entries: List<Entry>, val leaderCommit: Int)

data class Reply(val term: Int, val success: Boolean, val matchIndex: Int)

class Follower(var term: Int, val log: MutableList<Entry> = mutableListOf(), var commitIndex: Int = 0) {
    fun termAt(index: Int) = if (index == 0) 0 else log[index - 1].term

    fun receive(req: Append): Reply =
        TODO("term checks, the consistency check, then walk the entries, then commitIndex")
}
