// An append-only, partitioned log in one JVM: topics, partitions chosen by key hash,
// offsets, retention, and a consumer group that commits its offsets.

data class Record(val offset: Long, val key: String, val value: String)

class Partition(private val retain: Int) {
    private val records = ArrayList<Record>()   // records[i] has offset startOffset + i
    var startOffset = 0L                         // oldest offset still kept
        private set
    val endOffset get() = startOffset + records.size   // the offset the next append gets

    fun append(key: String, value: String): Long {
        val r = Record(endOffset, key, value)
        records.add(r)
        while (records.size > retain) { records.removeAt(0); startOffset++ }   // retention
        return r.offset
    }

    fun read(from: Long, max: Int): List<Record> {
        if (from < startOffset) throw IndexOutOfBoundsException("offset $from was deleted; log starts at $startOffset")
        val i = (from - startOffset).toInt()
        return records.subList(i, minOf(records.size, i + max)).toList()
    }
}

class Topic(val name: String, partitions: Int, retain: Int = 1_000) {
    val partitions = List(partitions) { Partition(retain) }
    fun partitionFor(key: String) = Math.floorMod(key.hashCode(), partitions.size)
    fun send(key: String, value: String): Pair<Int, Long> {
        val p = partitionFor(key)
        return p to partitions[p].append(key, value)
    }
}

class Group(val topic: Topic) {
    val committed = HashMap<Int, Long>()        // partition -> next offset to read
    val members = sortedSetOf<String>()

    // Round-robin: partition i goes to the (i mod n)-th member in sorted order.
    fun assignment(): Map<String, List<Int>> {
        val ms = members.toList()
        return ms.associateWith { m -> topic.partitions.indices.filter { ms[it % ms.size] == m } }
    }
}

// Reads one partition in batches of 3 and "crashes" while handling crashAt.
fun consume(log: Partition, group: Group, commitFirst: Boolean, crashAt: String?): List<String> {
    val handled = mutableListOf<String>()
    while (true) {
        val from = group.committed[0] ?: log.startOffset
        val batch = log.read(from, 3)
        if (batch.isEmpty()) return handled
        if (commitFirst) group.committed[0] = batch.last().offset + 1      // at-most-once
        for (r in batch) {
            if (r.value == crashAt) return handled                           // crash mid-batch
            handled += r.value
        }
        if (!commitFirst) group.committed[0] = batch.last().offset + 1     // at-least-once
    }
}

fun main() {
    val clicks = Topic("clicks", partitions = 3)
    for ((user, page) in listOf("ana" to "/home", "ben" to "/home", "cy" to "/cart", "ana" to "/cart",
                                "dee" to "/home", "ben" to "/pay", "ana" to "/pay")) {
        val (p, off) = clicks.send(user, page)
        println("send $user $page -> partition $p offset $off")
    }
    clicks.partitions.forEachIndexed { i, p ->
        println("partition $i: " + p.read(0, 10).joinToString { "${it.offset}:${it.key}${it.value}" })
    }

    val g = Group(clicks)
    g.members += listOf("c1", "c2"); println("members c1,c2    -> ${g.assignment()}")
    g.members += "c3";               println("c3 joins         -> ${g.assignment()}")
    g.members -= "c1";               println("c1 leaves        -> ${g.assignment()}")

    val log = Partition(retain = 100)
    for (i in 0..5) log.append("k", "e$i")
    for (commitFirst in listOf(true, false)) {
        val grp = Group(Topic("t", 1))
        val run1 = consume(log, grp, commitFirst, crashAt = "e4")
        val run2 = consume(log, grp, commitFirst, crashAt = null)     // the restarted consumer
        println((if (commitFirst) "commit, then process: " else "process, then commit: ") +
                "before crash $run1, after restart $run2")
    }

    val short = Partition(retain = 4)
    for (i in 0..5) short.append("k", "r$i")
    val stale = 1L
    try { short.read(stale, 10) } catch (e: IndexOutOfBoundsException) {
        println("retention: ${e.message}; reset to earliest -> " + short.read(short.startOffset, 10).map { it.value })
    }
}
