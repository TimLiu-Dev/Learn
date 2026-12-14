import java.util.Locale

// One row as an object: what an ORM or a List<Event> gives you.
class Event(val ts: Long, val user: Int, val country: String, val type: String, val amount: Long)

fun bestMs(runs: Int = 15, task: () -> Long): Pair<Double, Long> {
    var best = Double.MAX_VALUE; var result = 0L
    repeat(runs) {                                                  // early runs warm up the JIT (L16)
        val t = System.nanoTime(); result = task(); best = minOf(best, (System.nanoTime() - t) / 1e6)
    }
    return best to result
}

fun main() {
    val e = Events(10_000_000)
    val n = e.n
    val objects = ArrayList<Event>(n)
    for (i in 0 until n) objects += Event(e.ts[i], e.user[i], Events.COUNTRIES[e.country[i]], Events.TYPES[e.type[i]], e.amount[i])
    val shuffled = objects.shuffled(java.util.Random(1))                // same objects, scattered order
    val rows = LongArray(n * 5)                                         // row-major: ts, user, country, type, amount
    for (i in 0 until n) { rows[5 * i] = e.ts[i]; rows[5 * i + 1] = e.user[i].toLong(); rows[5 * i + 2] = e.country[i].toLong(); rows[5 * i + 3] = e.type[i].toLong(); rows[5 * i + 4] = e.amount[i] }

    println("SUM(amount) over %,d events".format(Locale.ROOT, n))
    fun report(name: String, r: Pair<Double, Long>) = println("%-34s %8.1f ms   sum %,d".format(Locale.ROOT, name, r.first, r.second))
    report("objects, allocation order", bestMs { var s = 0L; for (ev in objects) s += ev.amount; s })
    report("objects, shuffled order", bestMs { var s = 0L; for (ev in shuffled) s += ev.amount; s })
    report("row-major long[] (stride 5)", bestMs { var s = 0L; var i = 4; while (i < rows.size) { s += rows[i]; i += 5 }; s })
    report("column long[]", bestMs { var s = 0L; for (a in e.amount) s += a; s })
    println("bytes scanned: row-major %,d MB, column %,d MB".format(Locale.ROOT, rows.size * 8L / 1_000_000, n * 8L / 1_000_000))

    // SUM(amount) WHERE country = 'NZ' AND type = 'purchase'
    val nz = Events.COUNTRIES.indexOf("NZ"); val purchase = Events.TYPES.indexOf("purchase")
    println("SUM(amount) WHERE country = 'NZ' AND type = 'purchase'")
    report("early: build each row, then filter", bestMs {
        var s = 0L
        for (i in 0 until n) {
            val ev = Event(e.ts[i], e.user[i], Events.COUNTRIES[e.country[i]], Events.TYPES[e.type[i]], e.amount[i])
            if (ev.country == "NZ" && ev.type == "purchase") s += ev.amount
        }
        s
    })
    report("late: filter columns, then fetch", bestMs { sumLate(e, nz, purchase) })
    val sel = select(e.country, nz)
    println("selection vectors: %,d rows have NZ, %,d of those are purchases".format(Locale.ROOT, sel.size, refine(e.type, sel, purchase).size))
}

// Positions where col[i] == code: a selection vector.
fun select(col: IntArray, code: Int): IntArray {
    val out = IntArray(col.size); var k = 0
    for (i in col.indices) if (col[i] == code) out[k++] = i
    return out.copyOf(k)
}

// Keep only the positions whose value in a second column matches.
fun refine(col: IntArray, positions: IntArray, code: Int): IntArray {
    val out = IntArray(positions.size); var k = 0
    for (p in positions) if (col[p] == code) out[k++] = p
    return out.copyOf(k)
}

// Late materialisation: two cheap integer scans, then read amount only for the survivors.
fun sumLate(e: Events, country: Int, type: Int): Long {
    var s = 0L
    for (p in refine(e.type, select(e.country, country), type)) s += e.amount[p]
    return s
}
