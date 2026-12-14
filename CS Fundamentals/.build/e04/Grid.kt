// 2-D prefix sums (any rectangle's sum in O(1)) and difference arrays (any range add in O(1)).
import kotlin.random.Random

class RectSum(grid: Array<IntArray>) {
    private val rows = grid.size
    private val cols = grid.firstOrNull()?.size ?: 0
    private val p = Array(rows + 1) { LongArray(cols + 1) }   // p[r][c] = sum of rows 0 until r, cols 0 until c
    init {
        for (r in 0 until rows) for (c in 0 until cols)
            p[r + 1][c + 1] = grid[r][c] + p[r][c + 1] + p[r + 1][c] - p[r][c]   // the overlap was added twice
    }
    // Sum of rows r1 until r2 and columns c1 until c2: half-open, like L50's pre[to] - pre[from].
    fun sum(r1: Int, c1: Int, r2: Int, c2: Int): Long = p[r2][c2] - p[r1][c2] - p[r2][c1] + p[r1][c1]
}

// Add v to every a[i] with i in [from, to), for many (from, to, v), then read the array once.
fun rangeAdds(n: Int, adds: List<Triple<Int, Int, Int>>): LongArray {
    val d = LongArray(n + 1)                             // d[i] = a[i] - a[i - 1]
    for ((from, to, v) in adds) { d[from] += v.toLong(); d[to] -= v.toLong() }   // O(1) per range
    val a = LongArray(n)
    var run = 0L
    for (i in 0 until n) { run += d[i]; a[i] = run }    // a prefix sum undoes the differences
    return a
}

fun bruteSum(g: Array<IntArray>, r1: Int, c1: Int, r2: Int, c2: Int): Long {
    var s = 0L
    for (r in r1 until r2) for (c in c1 until c2) s += g[r][c]
    return s
}

fun main() {
    val g = arrayOf(intArrayOf(3, 0, 1, 4), intArrayOf(5, 6, 3, 2), intArrayOf(1, 2, 0, 1))
    val rs = RectSum(g)
    println("rows [1, 3) x cols [1, 3): ${rs.sum(1, 1, 3, 3)}")   // 6 + 3 + 2 + 0
    println("whole grid: ${rs.sum(0, 0, 3, 4)}")

    val rnd = Random(4)
    repeat(2000) {
        val rows = rnd.nextInt(1, 8); val cols = rnd.nextInt(1, 8)
        val grid = Array(rows) { IntArray(cols) { rnd.nextInt(-9, 10) } }
        val r = RectSum(grid)
        val r1 = rnd.nextInt(0, rows + 1); val r2 = rnd.nextInt(r1, rows + 1)
        val c1 = rnd.nextInt(0, cols + 1); val c2 = rnd.nextInt(c1, cols + 1)
        check(r.sum(r1, c1, r2, c2) == bruteSum(grid, r1, c1, r2, c2))
    }
    println("2,000 random rectangles agree with the brute-force sum")

    val n = 1000                                         // deliveries per block on a 1000 x 1000 city grid
    val city = Array(n) { IntArray(n) { rnd.nextInt(0, 5) } }
    val qs = List(1000) { val a = rnd.nextInt(0, n); val b = rnd.nextInt(0, n); intArrayOf(a, b, rnd.nextInt(a, n) + 1, rnd.nextInt(b, n) + 1) }
    var t0 = System.nanoTime()
    var s1 = 0L
    for (q in qs) s1 += bruteSum(city, q[0], q[1], q[2], q[3])
    val brute = (System.nanoTime() - t0) / 1e6
    t0 = System.nanoTime()
    val city2 = RectSum(city)
    val build = (System.nanoTime() - t0) / 1e6
    t0 = System.nanoTime()
    var s2 = 0L
    for (q in qs) s2 += city2.sum(q[0], q[1], q[2], q[3])
    val fast = (System.nanoTime() - t0) / 1e6
    check(s1 == s2)
    println("1,000 rectangle queries on 1000 x 1000: brute %.0f ms; prefix build %.1f ms + queries %.3f ms".format(brute, build, fast))

    val bookings = List(10_000) { val inDay = rnd.nextInt(0, 360); Triple(inDay, inDay + rnd.nextInt(1, 6), 1) }
    val occupied = rangeAdds(365, bookings)              // guests per night, check-out night excluded
    val naive = LongArray(365)
    for ((from, to, v) in bookings) for (d in from until to) naive[d] += v.toLong()
    check(occupied.contentEquals(naive))
    val busiest = occupied.indices.maxBy { occupied[it] }
    println("10,000 bookings: busiest night $busiest with ${occupied[busiest]} rooms (difference array == loop)")
}
