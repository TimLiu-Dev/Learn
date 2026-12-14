import java.util.Locale

// A zone map: the min and max of a column in every block of rows. Tiny, and built while writing.
class ZoneMap(col: LongArray, val block: Int = 65_536) {
    val min = LongArray((col.size + block - 1) / block) { b -> (b * block until minOf(col.size, (b + 1) * block)).minOf { col[it] } }
    val max = LongArray(min.size) { b -> (b * block until minOf(col.size, (b + 1) * block)).maxOf { col[it] } }
    fun mayContain(b: Int, lo: Long, hi: Long) = max[b] >= lo && min[b] <= hi
}

// SUM(amount) WHERE lo <= col <= hi, reading only the blocks the zone map can't rule out.
fun sumWhere(col: LongArray, amount: LongArray, lo: Long, hi: Long, zm: ZoneMap?): Pair<Long, Int> {
    val block = zm?.block ?: col.size
    var s = 0L; var read = 0
    for (b in 0 until (col.size + block - 1) / block) {
        if (zm != null && !zm.mayContain(b, lo, hi)) continue                     // skipped without reading
        read++
        for (i in b * block until minOf(col.size, (b + 1) * block)) if (col[i] in lo..hi) s += amount[i]
    }
    return s to read
}

fun main() {
    val e = Events(10_000_000)
    val ts = e.ts
    val user = LongArray(e.n) { e.user[it].toLong() }
    val tsMap = ZoneMap(ts); val userMap = ZoneMap(user)
    val blocks = tsMap.min.size
    println("%,d rows in %d blocks of 65,536; a zone map is %d longs per column".format(Locale.ROOT, e.n, blocks, 2 * blocks))

    fun run(name: String, col: LongArray, amount: LongArray, lo: Long, hi: Long, zm: ZoneMap) {
        var r = 0L to 0
        val full = bestMs { r = sumWhere(col, amount, lo, hi, null); r.first }
        val skip = bestMs { r = sumWhere(col, amount, lo, hi, zm); r.first }
        println("%-28s sum %,13d  blocks read %3d of %d  %6.2f ms vs %6.2f ms full scan".format(Locale.ROOT,
            name, r.first, r.second, blocks, skip.first, full.first))
    }
    val day10 = Events.START + 10 * 86_400_000L
    run("ts in one hour of day 10", ts, e.amount, day10, day10 + 3_600_000 - 1, tsMap)
    run("user = 42, arrival order", user, e.amount, 42, 42, userMap)

    // Sort the rows by user (a counting sort: users are 1..100,000) and build the zone map again.
    val start = IntArray(100_002)
    for (u in e.user) start[u + 1]++
    for (u in 1 until start.size) start[u] += start[u - 1]
    val userSorted = LongArray(e.n); val amountSorted = LongArray(e.n)
    for (i in 0 until e.n) { val p = start[e.user[i]]++; userSorted[p] = user[i]; amountSorted[p] = e.amount[i] }
    run("user = 42, sorted by user", userSorted, amountSorted, 42, 42, ZoneMap(userSorted))
}

fun bestMs(runs: Int = 15, task: () -> Long): Pair<Double, Long> {
    var best = Double.MAX_VALUE; var result = 0L
    repeat(runs) { val t = System.nanoTime(); result = task(); best = minOf(best, (System.nanoTime() - t) / 1e6) }
    return best to result
}
