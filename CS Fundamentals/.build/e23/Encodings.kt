import java.util.Locale

fun main() {
    val e = Events(10_000_000)
    val n = e.n
    fun mb(bytes: Long) = bytes / 1e6
    fun row(col: String, enc: String, plain: Long, encoded: Long) =
        println("%-8s %-30s %7.1f MB -> %6.1f MB  %5.1fx".format(Locale.ROOT, col, enc, mb(plain), mb(encoded), plain.toDouble() / encoded))

    // Strings as length + bytes (like Parquet's PLAIN byte arrays) vs a dictionary of 12 plus 4-bit codes.
    val plainCountry = e.country.sumOf { 4L + Events.COUNTRIES[it].length }
    val cBits = BitPack.width(Events.COUNTRIES.size - 1L)
    row("country", "dictionary + $cBits-bit codes", plainCountry, Events.COUNTRIES.sumOf { 4L + it.length } + n * cBits / 8L)
    val tBits = BitPack.width(Events.TYPES.size - 1L)
    row("type", "dictionary + $tBits-bit codes", e.type.sumOf { 4L + Events.TYPES[it].length }, n * tBits / 8L + 40)
    val uBits = BitPack.width(e.user.max().toLong())
    row("user", "bit-packed, $uBits bits", 4L * n, (n.toLong() * uBits + 7) / 8)
    val deltas = LongArray(n) { if (it == 0) 0 else e.ts[it] - e.ts[it - 1] }
    val dBits = BitPack.width(deltas.max())
    row("ts", "delta + $dBits-bit packed", 8L * n, 8 + (n.toLong() * dBits + 7) / 8)
    val amountFor = ForBlocks(e.amount)
    row("amount", "frame of reference, 1024/block", 8L * n, amountFor.bytes())
    val zeroBlocks = amountFor.widths.count { it == 0 }
    println("amount: %d of %d blocks are all zero; the rest need up to %d bits".format(Locale.ROOT, zeroBlocks, amountFor.widths.size, amountFor.widths.max()))

    // Order matters. Sorting the rows by one column helps that column and the columns that follow it.
    val sortedCountry = e.country.sortedArray()
    println("country runs: %,d in arrival order, %,d once sorted".format(Locale.ROOT, runs(e.country), runs(sortedCountry)))
    val byType = LongArray(n); var k = 0
    for (t in Events.TYPES.indices) for (i in 0 until n) if (e.type[i] == t) byType[k++] = e.amount[i]
    val sortedFor = ForBlocks(byType)
    println("amount, rows sorted by type: %.1f MB, %d of %d blocks all zero".format(Locale.ROOT,
        mb(sortedFor.bytes()), sortedFor.widths.count { it == 0 }, sortedFor.widths.size))

    // Scan speed: summing a column straight from its encoded form.
    val packedTs = BitPack.pack(deltas, dBits)
    report2("SUM(amount) plain long[]", bestMs { var s = 0L; for (a in e.amount) s += a; s })
    report2("SUM(amount) from FOR blocks", bestMs { amountFor.sum() })
    report2("MAX(ts) plain long[]", bestMs { var m = 0L; for (t in e.ts) m = maxOf(m, t); m })
    report2("MAX(ts) by decoding deltas", bestMs { var t = e.ts[0]; for (i in 1 until n) t += BitPack.get(packedTs, dBits, i); t })
}

fun report2(name: String, r: Pair<Double, Long>) = println("%-30s %7.1f ms  -> %,d".format(Locale.ROOT, name, r.first, r.second))

fun bestMs(runs: Int = 15, task: () -> Long): Pair<Double, Long> {
    var best = Double.MAX_VALUE; var result = 0L
    repeat(runs) { val t = System.nanoTime(); result = task(); best = minOf(best, (System.nanoTime() - t) / 1e6) }
    return best to result
}
