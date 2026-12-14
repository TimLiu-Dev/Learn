// 2-D difference array: add v to every cell of many rectangles in O(1) each,
// then one 2-D prefix-sum pass reads out the whole grid.
import kotlin.random.Random

// Each add is (r1, c1, r2, c2, v): rows r1 until r2, columns c1 until c2.
fun paint(rows: Int, cols: Int, adds: List<IntArray>): Array<LongArray> {
    val d = Array(rows + 1) { LongArray(cols + 1) }
    for ((r1, c1, r2, c2, v) in adds) {                  // four corners, inclusion-exclusion in reverse
        d[r1][c1] += v.toLong(); d[r1][c2] -= v.toLong()
        d[r2][c1] -= v.toLong(); d[r2][c2] += v.toLong()
    }
    val g = Array(rows) { LongArray(cols) }
    for (r in 0 until rows) for (c in 0 until cols)      // 2-D running sum, as in RectSum
        g[r][c] = d[r][c] + (if (r > 0) g[r - 1][c] else 0) + (if (c > 0) g[r][c - 1] else 0) -
                (if (r > 0 && c > 0) g[r - 1][c - 1] else 0)
    return g
}

fun main() {
    val g = paint(4, 5, listOf(intArrayOf(0, 0, 2, 3, 1), intArrayOf(1, 2, 4, 5, 10)))
    for (row in g) println(row.joinToString(" ") { "%2d".format(it) })

    val rnd = Random(9)
    repeat(500) {
        val rows = rnd.nextInt(1, 9); val cols = rnd.nextInt(1, 9)
        val adds = List(rnd.nextInt(0, 6)) {
            val r1 = rnd.nextInt(0, rows); val c1 = rnd.nextInt(0, cols)
            intArrayOf(r1, c1, rnd.nextInt(r1, rows) + 1, rnd.nextInt(c1, cols) + 1, rnd.nextInt(-5, 6))
        }
        val brute = Array(rows) { LongArray(cols) }
        for ((r1, c1, r2, c2, v) in adds) for (r in r1 until r2) for (c in c1 until c2) brute[r][c] += v.toLong()
        check(paint(rows, cols, adds).zip(brute).all { (a, b) -> a.contentEquals(b) })
    }
    println("500 random paint jobs agree with painting cell by cell")
}
