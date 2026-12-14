import kotlin.random.Random

data class Member(val id: Int, val name: String)
data class Loan(val id: Int, val memberId: Int)

// Every algorithm reports the same thing: how many pairs matched, and a checksum of which pairs.
class Result { var rows = 0; var sum = 0L
    fun emit(m: Member, l: Loan) { rows++; sum += l.id * 31L + m.id }
    override fun toString() = "%,7d rows  checksum %d".format(rows, sum) }

// 1. Nested loop: compare every pair. Works for ANY join condition.
fun nestedLoop(members: List<Member>, loans: List<Loan>) = Result().apply {
    for (m in members) for (l in loans) if (m.id == l.memberId) emit(m, l)
}

// 2a. Index nested loop, hash index: the index on loans.member_id already exists.
fun indexNestedLoopHash(members: List<Member>, index: Map<Int, List<Loan>>) = Result().apply {
    for (m in members) index[m.id]?.forEach { emit(m, it) }
}

// 2b. Index nested loop, sorted index (think B-tree leaf level): binary search, then walk right.
fun indexNestedLoopSorted(members: List<Member>, sorted: List<Loan>) = Result().apply {
    for (m in members) {
        var lo = 0; var hi = sorted.size                   // first position with memberId >= m.id
        while (lo < hi) { val mid = (lo + hi) ushr 1; if (sorted[mid].memberId < m.id) lo = mid + 1 else hi = mid }
        while (lo < sorted.size && sorted[lo].memberId == m.id) emit(m, sorted[lo++])
    }
}

// 3. Hash join: BUILD a hash table on the smaller input, then PROBE it with each row of the other.
fun hashJoin(members: List<Member>, loans: List<Loan>) = Result().apply {
    val table = HashMap<Int, MutableList<Member>>()
    for (m in members) table.getOrPut(m.id) { mutableListOf() } += m           // build
    for (l in loans) table[l.memberId]?.forEach { m -> emit(m, l) }             // probe
}

// 4. Sort-merge join: sort both inputs on the key, then walk them together like merge sort.
fun sortMerge(members: List<Member>, loans: List<Loan>, presorted: Boolean = false) = Result().apply {
    val ms = if (presorted) members else members.sortedBy { it.id }
    val ls = if (presorted) loans else loans.sortedBy { it.memberId }
    var i = 0; var j = 0
    while (i < ms.size && j < ls.size) {
        val a = ms[i].id; val b = ls[j].memberId
        when {
            a < b -> i++
            a > b -> j++
            else -> {                                       // equal keys: emit the whole group on each side
                val jStart = j
                while (i < ms.size && ms[i].id == a) {
                    j = jStart
                    while (j < ls.size && ls[j].memberId == a) emit(ms[i], ls[j++])
                    i++
                }
            }
        }
    }
}

fun time(label: String, block: () -> Result) {
    repeat(3) { block() }                                     // warm-up: let the JIT compile it
    val runs = (1..5).map { val t0 = System.nanoTime(); val r = block(); (System.nanoTime() - t0) to r }
    val us = runs.map { it.first / 1e3 }.sorted()[2]           // median of 5, in microseconds
    println("%-26s %s  %,11.1f µs".format(label, runs[0].second, us))
}

fun main() {
    val rnd = Random(42)
    val members = (0 until 2_000).map { Member(it, "m$it") }.shuffled(rnd)
    val loans = (0 until 200_000).map { Loan(it, rnd.nextInt(2_600)) }   // about 1 in 4 point at no member
    val hashIndex = loans.groupBy { it.memberId }                        // "CREATE INDEX", built in advance
    val sortedIndex = loans.sortedBy { it.memberId }
    val membersSorted = members.sortedBy { it.id }

    println("A. every member (2,000) joined to loans (200,000)")
    time("nested loop") { nestedLoop(members, loans) }
    time("index NL, hash index") { indexNestedLoopHash(members, hashIndex) }
    time("index NL, sorted index") { indexNestedLoopSorted(members, sortedIndex) }
    time("hash join (build members)") { hashJoin(members, loans) }
    time("sort-merge (sorts both)") { sortMerge(members, loans) }
    time("sort-merge (presorted)") { sortMerge(membersSorted, sortedIndex, presorted = true) }

    val five = members.take(5)
    println("B. five members (a WHERE kept 5) joined to loans")
    time("nested loop") { nestedLoop(five, loans) }
    time("index NL, hash index") { indexNestedLoopHash(five, hashIndex) }
    time("index NL, sorted index") { indexNestedLoopSorted(five, sortedIndex) }
    time("hash join (build members)") { hashJoin(five, loans) }
    time("sort-merge (sorts both)") { sortMerge(five, loans) }
}
