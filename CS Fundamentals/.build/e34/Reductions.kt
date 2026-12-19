import java.util.Random

// A graph on n ≤ 30 vertices as bitmasks: adj[v] has bit u set when u–v is an edge.
fun randomGraph(n: Int, percent: Int, rnd: Random): IntArray {
    val adj = IntArray(n)
    for (u in 0 until n) for (v in u + 1 until n) if (rnd.nextInt(100) < percent) {
        adj[u] = adj[u] or (1 shl v); adj[v] = adj[v] or (1 shl u)
    }
    return adj
}

fun complement(adj: IntArray): IntArray {
    val all = (1 shl adj.size) - 1
    return IntArray(adj.size) { v -> all and adj[v].inv() and (1 shl v).inv() }   // no self-loops
}

fun members(s: Int, n: Int) = (0 until n).filter { s shr it and 1 == 1 }
fun isIndependent(adj: IntArray, s: Int) = members(s, adj.size).all { adj[it] and s == 0 }
fun isClique(adj: IntArray, s: Int) = members(s, adj.size).all { v -> (s and (1 shl v).inv()) and adj[v].inv() == 0 }
fun isCover(adj: IntArray, s: Int) = (0 until adj.size).all { v -> s shr v and 1 == 1 || adj[v] and s.inv() == 0 }

// Brute force over all 2^n subsets: the slow, obviously correct oracle.
fun best(n: Int, ok: (Int) -> Boolean, better: (Int, Int) -> Boolean): Int {
    var b = -1
    for (s in 0 until (1 shl n)) if (ok(s) && (b == -1 || better(Integer.bitCount(s), Integer.bitCount(b)))) b = s
    return b
}

fun main() {
    val cycle = IntArray(5) { v -> (1 shl ((v + 1) % 5)) or (1 shl ((v + 4) % 5)) }
    val i5 = best(5, { isIndependent(cycle, it) }) { a, b -> a > b }
    val c5 = best(5, { isCover(cycle, it) }) { a, b -> a < b }
    val k5 = best(5, { isClique(complement(cycle), it) }) { a, b -> a > b }
    println("5-cycle: independent ${members(i5, 5)}, cover ${members(c5, 5)}, clique of complement ${members(k5, 5)}")

    val rnd = Random(34)
    var sumRule = 0; var cliqueRule = 0; var mapsBack = 0
    repeat(200) {
        val n = 9
        val g = randomGraph(n, 40, rnd)
        val ind = best(n, { isIndependent(g, it) }) { a, b -> a > b }
        val vc = best(n, { isCover(g, it) }) { a, b -> a < b }
        val cq = best(n, { isClique(complement(g), it) }) { a, b -> a > b }
        if (Integer.bitCount(ind) + Integer.bitCount(vc) == n) sumRule++
        if (Integer.bitCount(ind) == Integer.bitCount(cq)) cliqueRule++
        val all = (1 shl n) - 1
        if (isIndependent(g, all and vc.inv()) && isCover(g, all and ind.inv())) mapsBack++
    }
    println("200 random graphs on 9 vertices:")
    println("  largest independent set + smallest cover = n:   $sumRule of 200")
    println("  largest independent set = largest clique of G': $cliqueRule of 200")
    println("  complements of solutions are solutions:         $mapsBack of 200")
}
