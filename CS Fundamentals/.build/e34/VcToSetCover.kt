import java.util.Random

// The reduction: vertex cover (G, k) -> set cover. The universe is G's edges; vertex v becomes
// the set of edges touching v. A choice of k sets covers every edge exactly when those k vertices do.
fun reduce(n: Int, edges: List<IntArray>): List<Set<Int>> =
    List(n) { v -> edges.indices.filter { e -> edges[e][0] == v || edges[e][1] == v }.toSet() }

fun smallestSetCover(universe: Int, sets: List<Set<Int>>): Int =        // a bitmask of chosen sets
    (0 until (1 shl sets.size)).filter { m -> sets.indices.filter { m shr it and 1 == 1 }.flatMap { sets[it] }.toSet().size == universe }
        .minBy { Integer.bitCount(it) }

fun isVertexCover(edges: List<IntArray>, s: Int) = edges.all { (u, v) -> s shr u and 1 == 1 || s shr v and 1 == 1 }

fun smallestVertexCover(n: Int, edges: List<IntArray>): Int =
    (0 until (1 shl n)).filter { isVertexCover(edges, it) }.minBy { Integer.bitCount(it) }

fun main() {
    val rnd = Random(35)
    var sameSize = 0; var mapsBack = 0
    repeat(200) { t ->
        val n = 8
        val edges = mutableListOf<IntArray>()
        for (u in 0 until n) for (v in u + 1 until n) if (rnd.nextInt(100) < 35) edges += intArrayOf(u, v)
        val sets = reduce(n, edges)
        val chosen = smallestSetCover(edges.size, sets)
        if (t == 0) println("first graph: $n vertices, ${edges.size} edges -> ${sets.size} sets over a universe of ${edges.size} edges")
        if (Integer.bitCount(chosen) == Integer.bitCount(smallestVertexCover(n, edges))) sameSize++
        if (isVertexCover(edges, chosen)) mapsBack++                   // set i chosen -> vertex i chosen
    }
    println("200 random graphs: smallest set cover = smallest vertex cover in $sameSize")
    println("chosen sets, read as vertices, form a vertex cover in $mapsBack")
}
