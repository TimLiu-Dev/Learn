import java.util.Random
import kotlin.math.hypot
import kotlin.math.ln

// ---------- vertex cover: take both ends of any uncovered edge (a maximal matching) ----------
fun approxCover(edges: List<IntArray>): Set<Int> {
    val cover = mutableSetOf<Int>()
    for ((u, v) in edges) if (u !in cover && v !in cover) { cover += u; cover += v }
    return cover
}

fun covers(edges: List<IntArray>, mask: Int) = edges.all { (u, v) -> (mask shr u and 1) == 1 || (mask shr v and 1) == 1 }

fun optimalCover(n: Int, edges: List<IntArray>): Int =
    (0 until (1 shl n)).filter { covers(edges, it) }.minOf { Integer.bitCount(it) }

// ---------- metric TSP: walk a minimum spanning tree in preorder ----------
fun tourLength(d: Array<DoubleArray>, order: List<Int>) =
    order.indices.sumOf { d[order[it]][order[(it + 1) % order.size]] }

fun mstTour(d: Array<DoubleArray>): Pair<Double, List<Int>> {
    val n = d.size
    val inTree = BooleanArray(n); val best = DoubleArray(n) { Double.MAX_VALUE }; val parent = IntArray(n) { -1 }
    best[0] = 0.0
    var weight = 0.0
    repeat(n) {                                                   // Prim, O(n^2)
        val u = (0 until n).filter { !inTree[it] }.minBy { best[it] }
        inTree[u] = true; weight += best[u]
        for (v in 0 until n) if (!inTree[v] && d[u][v] < best[v]) { best[v] = d[u][v]; parent[v] = u }
    }
    val order = mutableListOf<Int>()
    fun visit(u: Int) { order += u; for (v in 0 until n) if (parent[v] == u) visit(v) }
    visit(0)
    return weight to order
}

fun optimalTour(d: Array<DoubleArray>): Double {
    var best = Double.MAX_VALUE
    fun extend(path: MutableList<Int>, used: BooleanArray) {
        if (path.size == d.size) { best = minOf(best, tourLength(d, path)); return }
        for (v in 1 until d.size) if (!used[v]) {
            used[v] = true; path += v; extend(path, used); path.removeAt(path.size - 1); used[v] = false
        }
    }
    extend(mutableListOf(0), BooleanArray(d.size).also { it[0] = true })
    return best
}

// ---------- set cover: repeatedly take the set covering the most uncovered elements ----------
fun greedyCover(universe: Int, sets: List<Set<Int>>): Int {
    val left = (0 until universe).toMutableSet()
    var picked = 0
    while (left.isNotEmpty()) {
        val s = sets.maxBy { set -> set.count { it in left } }        // first of the largest, on ties
        left -= s; picked++
    }
    return picked
}

fun optimalSetCover(universe: Int, sets: List<Set<Int>>): Int =
    (1 until (1 shl sets.size)).filter { m -> sets.indices.filter { m shr it and 1 == 1 }.flatMap { sets[it] }.toSet().size == universe }
        .minOf { Integer.bitCount(it) }

// Two rows of 2^k - 1 columns; block i holds 2^(i-1) whole columns. Optimum: the 2 rows. Greedy: all k blocks.
fun trap(k: Int): Pair<Int, List<Set<Int>>> {
    val cols = (1 shl k) - 1
    val rows = listOf((0 until cols).toSet(), (cols until 2 * cols).toSet())
    val blocks = (1..k).map { i -> ((1 shl (i - 1)) - 1 until (1 shl i) - 1).flatMap { c -> listOf(c, cols + c) }.toSet() }
    return 2 * cols to rows + blocks
}

fun main() {
    val rnd = Random(2033)
    var worst = 0.0; var sum = 0.0
    repeat(200) {
        val edges = mutableListOf<IntArray>()
        for (u in 0 until 10) for (v in u + 1 until 10) if (rnd.nextInt(10) < 3) edges += intArrayOf(u, v)
        val c = approxCover(edges)
        check(covers(edges, c.sumOf { 1 shl it })) { "not a cover" }
        val ratio = c.size.toDouble() / maxOf(1, optimalCover(10, edges))
        check(ratio <= 2.0) { "ratio $ratio breaks the proof" }
        worst = maxOf(worst, ratio); sum += ratio
    }
    println("vertex cover, 200 random graphs on 10 vertices: worst ratio %.3f, mean %.3f, proven bound 2".format(worst, sum / 200))
    val matching = (0 until 5).map { intArrayOf(2 * it, 2 * it + 1) }
    println("  tight case, 5 separate edges: approx ${approxCover(matching).size}, optimum ${optimalCover(10, matching)}")

    worst = 0.0; sum = 0.0
    repeat(200) {
        val pts = List(8) { intArrayOf(rnd.nextInt(100), rnd.nextInt(100)) }
        val d = Array(8) { i -> DoubleArray(8) { j -> hypot((pts[i][0] - pts[j][0]).toDouble(), (pts[i][1] - pts[j][1]).toDouble()) } }
        val (mst, order) = mstTour(d)
        val opt = optimalTour(d)
        check(mst <= opt + 1e-9) { "MST longer than the optimal tour" }
        val ratio = tourLength(d, order) / opt
        check(ratio <= 2.0 + 1e-9) { "ratio $ratio breaks the proof" }
        worst = maxOf(worst, ratio); sum += ratio
    }
    println("metric TSP, 200 random 8-city maps: worst ratio %.3f, mean %.3f, proven bound 2".format(worst, sum / 200))

    worst = 0.0; sum = 0.0
    val bound = ln(12.0) + 1
    repeat(200) {
        val sets = List(8) { (0 until 12).filter { rnd.nextInt(10) < 3 }.toMutableSet() }
        for (e in 0 until 12) if (sets.none { e in it }) sets[rnd.nextInt(8)] += e
        val ratio = greedyCover(12, sets).toDouble() / optimalSetCover(12, sets)
        check(ratio <= bound) { "ratio $ratio breaks the proof" }
        worst = maxOf(worst, ratio); sum += ratio
    }
    println("set cover, 200 random instances (12 elements, 8 sets): worst ratio %.3f, mean %.3f, proven bound ln 12 + 1 = %.3f".format(worst, sum / 200, bound))
    for (k in listOf(4, 10)) {
        val (u, sets) = trap(k)
        println("  greedy's trap, k = $k ($u elements): greedy ${greedyCover(u, sets)} sets, optimum 2")
    }
}
