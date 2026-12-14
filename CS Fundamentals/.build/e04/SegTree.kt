// Segment tree: any associative operation (min, max, sum) over a range, with point updates.
// Leaves live at t[n .. 2n-1]; node i combines its children 2i and 2i + 1. Both operations are O(log n).
import kotlin.random.Random

class SegTree(values: LongArray, private val identity: Long, private val op: (Long, Long) -> Long) {
    private val n = values.size
    val t = LongArray(2 * n)
    init {
        values.copyInto(t, n)                            // leaves
        for (i in n - 1 downTo 1) t[i] = op(t[2 * i], t[2 * i + 1])   // parents, bottom-up
    }
    fun set(index: Int, value: Long) {
        var i = index + n
        t[i] = value
        while (i > 1) { i /= 2; t[i] = op(t[2 * i], t[2 * i + 1]) }   // fix the path to the root
    }
    fun query(from: Int, to: Int): Long {                // op over [from, to)
        var res = identity
        var l = from + n; var r = to + n
        while (l < r) {
            if (l and 1 == 1) res = op(res, t[l++])      // l is a right child: take it, step right
            if (r and 1 == 1) res = op(res, t[--r])      // r is a right child: take its left sibling
            l /= 2; r /= 2                               // climb one level
        }
        return res
    }
}

fun main() {
    val a = longArrayOf(5, 2, 8, 6, 1, 9, 3, 7)
    val mins = SegTree(a, Long.MAX_VALUE) { x, y -> minOf(x, y) }
    println("tree: ${mins.t.drop(1)}")                   // t[1] is the root: the minimum of everything
    println("min [2, 6) = ${mins.query(2, 6)}")
    mins.set(4, 10)
    println("after a[4] = 10: min [2, 6) = ${mins.query(2, 6)}, tree: ${mins.t.drop(1)}")

    val rnd = Random(20)
    val ops = listOf<Triple<String, Long, (Long, Long) -> Long>>(
        Triple("min", Long.MAX_VALUE) { x, y -> minOf(x, y) }, Triple("sum", 0L) { x, y -> x + y })
    for ((name, id, op) in ops) {
        repeat(200) {
            val n = rnd.nextInt(1, 40)
            val arr = LongArray(n) { rnd.nextLong(-50, 51) }
            val st = SegTree(arr, id, op)
            repeat(200) {
                if (rnd.nextBoolean()) {
                    val k = rnd.nextInt(n); val v = rnd.nextLong(-50, 51)
                    st.set(k, v); arr[k] = v
                } else {
                    val from = rnd.nextInt(0, n + 1); val to = rnd.nextInt(from, n + 1)
                    var expected = id
                    for (k in from until to) expected = op(expected, arr[k])
                    check(st.query(from, to) == expected) { "$name [$from, $to)" }
                }
            }
        }
        println("$name: 40,000 random updates and queries agree with a plain array")
    }
}
