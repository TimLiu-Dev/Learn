import java.util.Locale
import java.util.Random   // java.util.Random, so Kotlin and Java draw the same numbers

// A sorted postings list with a skip pointer at the start of every block of `block` entries.
class SkipList(val ids: IntArray, val block: Int) {
    var comparisons = 0L
    // First index i >= from with ids[i] >= target, jumping whole blocks while their first id is still small.
    fun advance(from: Int, target: Int): Int {
        var i = from
        while (true) {
            val nextBlock = (i / block + 1) * block
            if (nextBlock >= ids.size) break
            comparisons++
            if (ids[nextBlock] <= target) i = nextBlock else break
        }
        while (i < ids.size) { comparisons++; if (ids[i] >= target) break; i++ }
        return i
    }
}

fun intersectLinear(a: IntArray, b: IntArray): Pair<Int, Long> {
    var i = 0; var j = 0; var found = 0; var cmp = 0L
    while (i < a.size && j < b.size) {
        cmp++
        when {
            a[i] < b[j] -> i++
            a[i] > b[j] -> j++
            else -> { found++; i++; j++ }
        }
    }
    return found to cmp
}

// Walk the SHORT list; for each id, advance in the long one using its skips.
fun intersectSkipping(short: IntArray, long: SkipList): Int {
    var i = 0; var found = 0
    for (id in short) {
        i = long.advance(i, id)
        if (i == long.ids.size) break
        if (long.ids[i] == id) found++
    }
    return found
}

fun sortedIds(rnd: Random, n: Int, maxGap: Int): IntArray {
    var x = 0
    return IntArray(n) { x += 1 + rnd.nextInt(maxGap); x }
}

fun main() {
    val rnd = Random(42)
    val common = sortedIds(rnd, 1_000_000, 39)        // a common word: 1M docs, ids up to ~20M
    val rare = sortedIds(rnd, 1_000, 39_999)          // a rare word: 1,000 docs over the same range
    val (found, cmp) = intersectLinear(common, rare)
    println("linear merge:      %d matches, %,d comparisons".format(Locale.ROOT, found, cmp))
    for (block in listOf(128, 1_000)) {
        val skips = SkipList(common, block)
        val f = intersectSkipping(rare, skips)
        println("skips every %5d: %d matches, %,d comparisons".format(Locale.ROOT, block, f, skips.comparisons))
    }
    // Time each, after warm-up (L16): best of 20 runs.
    fun best(task: () -> Int): Double = (1..40).map { val t = System.nanoTime(); task(); (System.nanoTime() - t) / 1e6 }.drop(20).min()
    println("time: linear %.3f ms, skips(128) %.3f ms".format(Locale.ROOT,
        best { intersectLinear(common, rare).first }, best { intersectSkipping(rare, SkipList(common, 128)) }))
}
