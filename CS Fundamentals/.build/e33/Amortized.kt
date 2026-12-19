// Three amortised analyses, each checked by counting the real work.

// Binary counter: an increment flips the trailing 1s to 0, then one 0 to 1.
fun increment(bits: IntArray): Int {
    var i = 0
    while (bits[i] == 1) { bits[i] = 0; i++ }
    bits[i] = 1
    return i + 1                                     // bits flipped: the actual cost
}

// A growable array that counts element copies. It doubles when full,
// and halves when it's down to 1/shrinkAt of its capacity.
class Table(private val shrinkAt: Int) {
    var cap = 1; var size = 0; var copies = 0L
    private fun resize(newCap: Int) { copies += size; cap = newCap }
    fun push() { if (size == cap) resize(2 * cap); size++ }
    fun pop() { size--; if (cap > 1 && size <= cap / shrinkAt) resize(cap / 2) }
}

fun main() {
    println("binary counter: amortised cost = actual flips + change in potential (number of 1 bits)")
    val bits = IntArray(64)
    var phi = 0
    for (k in 1..8) {
        val flips = increment(bits)
        val newPhi = bits.sum()
        println("  %4s  flips %d  potential %d  amortised %d".format(
            bits.take(4).reversed().joinToString(""), flips, newPhi, flips + newPhi - phi))
        phi = newPhi
    }
    val counter = IntArray(64)
    val n = 1_000_000
    var total = 0L
    repeat(n) { total += increment(counter) }
    println("  $n increments: $total flips, under 2n = ${2L * n}")

    println("doubling array, accounting method: each append pays 3 into a bank")
    val t = Table(4)
    var bank = 0L
    var lowest = Long.MAX_VALUE
    repeat(n) {
        val before = t.copies
        t.push()
        bank += 3 - 1 - (t.copies - before)          // deposit 3, pay 1 for the write and 1 per copy
        lowest = minOf(lowest, bank)
    }
    println("  $n appends: ${t.copies} copies, lowest bank balance $lowest")

    println("shrinking: 10000 pop/push pairs starting at size 1025, capacity 2048")
    for (shrinkAt in listOf(2, 4)) {
        val s = Table(shrinkAt)
        repeat(1025) { s.push() }
        val start = s.copies
        repeat(10_000) { s.pop(); s.push() }
        println("  halve at 1/$shrinkAt full: ${s.copies - start} copies")
    }
}
