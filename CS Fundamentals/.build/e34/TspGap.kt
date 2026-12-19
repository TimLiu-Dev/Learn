import java.util.Random

// Hamiltonian cycle -> TSP with a gap: edges of G cost 1, non-edges cost rho·n + 1.
fun optimalTour(d: Array<IntArray>): Int {
    val n = d.size
    var best = Int.MAX_VALUE
    fun extend(last: Int, used: Int, cost: Int, count: Int) {
        if (cost >= best) return
        if (count == n) { best = minOf(best, cost + d[last][0]); return }
        for (v in 1 until n) if (used shr v and 1 == 0) extend(v, used or (1 shl v), cost + d[last][v], count + 1)
    }
    extend(0, 1, 0, 1)
    return best
}

fun hasHamiltonianCycle(adj: Array<BooleanArray>): Boolean {
    val n = adj.size
    fun extend(last: Int, used: Int, count: Int): Boolean =
        if (count == n) adj[last][0]
        else (1 until n).any { v -> used shr v and 1 == 0 && adj[last][v] && extend(v, used or (1 shl v), count + 1) }
    return extend(0, 1, 1)
}

fun main() {
    val n = 8; val rho = 2
    val rnd = Random(39)
    var ham = 0; var hamAtN = 0; var other = 0; var otherAbove = 0; var cheapestOther = Int.MAX_VALUE
    repeat(200) {
        val adj = Array(n) { BooleanArray(n) }
        for (u in 0 until n) for (v in u + 1 until n) if (rnd.nextInt(100) < 35) { adj[u][v] = true; adj[v][u] = true }
        val d = Array(n) { u -> IntArray(n) { v -> if (adj[u][v]) 1 else rho * n + 1 } }
        val opt = optimalTour(d)
        if (hasHamiltonianCycle(adj)) { ham++; if (opt == n) hamAtN++ }
        else { other++; if (opt > rho * n) otherAbove++; cheapestOther = minOf(cheapestOther, opt) }
    }
    println("200 random graphs on $n vertices; non-edges cost rho·n + 1 = ${rho * n + 1}")
    println("  Hamiltonian: $ham, and the optimal tour costs exactly n = $n in $hamAtN of them")
    println("  not Hamiltonian: $other, and the optimal tour costs more than rho·n = ${rho * n} in $otherAbove (cheapest $cheapestOther)")
    println("so a rho = $rho approximation returns <= ${rho * n} exactly for the Hamiltonian graphs")
}
