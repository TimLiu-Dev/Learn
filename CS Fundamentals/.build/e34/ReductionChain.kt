import java.util.Random

// SAT -> 3-SAT -> independent set -> vertex cover -> clique, then a clique solver, then every
// answer mapped back through each step and checked against the ORIGINAL formula.
// Literals are +v / -v. Graphs are bitmasks (at most 63 vertices).

fun satisfies(clauses: List<IntArray>, value: BooleanArray) = clauses.all { c -> c.any { (it > 0) == value[Math.abs(it)] } }

fun bruteForceSat(clauses: List<IntArray>, vars: Int) = (0 until (1 shl vars)).any { m ->
    satisfies(clauses, BooleanArray(vars + 1) { v -> v > 0 && m shr (v - 1) and 1 == 1 })
}

// Step 1: SAT -> 3-SAT. Returns the clauses and the new variable count.
fun toThreeSat(clauses: List<IntArray>, vars: Int): Pair<List<IntArray>, Int> {
    val out = mutableListOf<IntArray>()
    var next = vars
    for (c in clauses) when (c.size) {
        1 -> out += intArrayOf(c[0], c[0], c[0])
        2 -> out += intArrayOf(c[0], c[1], c[1])
        3 -> out += c
        else -> {
            out += intArrayOf(c[0], c[1], ++next)
            for (i in 2 until c.size - 2) { out += intArrayOf(-next, c[i], next + 1); next++ }
            out += intArrayOf(-next, c[c.size - 2], c[c.size - 1])
        }
    }
    return out to next
}

// Step 2: 3-SAT -> independent set (G, k = #clauses).
fun threeSatToIs(clauses: List<IntArray>): LongArray {
    val lits = clauses.flatMap { it.toList() }
    return LongArray(lits.size) { a ->
        var mask = 0L
        for (b in lits.indices) if (a != b && (a / 3 == b / 3 || lits[a] == -lits[b])) mask = mask or (1L shl b)
        mask
    }
}

// Steps 3 and 4: independent set (G, k) -> vertex cover (G, n - k) -> clique (complement of G, n - (n - k)).
fun complement(adj: LongArray): LongArray {
    val all = (1L shl adj.size) - 1
    return LongArray(adj.size) { v -> all and adj[v].inv() and (1L shl v).inv() }
}

// The solver only ever sees the final clique instance. Search with a bound: a clique holds at most one
// vertex from each independent set, so a greedy split of the candidates into independent sets caps it.
fun colourBound(adj: LongArray, cand: Long): Int {
    var rest = cand; var count = 0
    while (rest != 0L) {
        var others = rest
        var cls = 0L
        while (others != 0L) {
            val u = java.lang.Long.numberOfTrailingZeros(others)
            cls = cls or (1L shl u)
            others = others and adj[u].inv() and (1L shl u).inv()
        }
        rest = rest and cls.inv(); count++
    }
    return count
}

fun findClique(adj: LongArray, cand: Long, chosen: Long, need: Int): Long? {
    if (need == 0) return chosen
    if (colourBound(adj, cand) < need) return null
    val bit = java.lang.Long.lowestOneBit(cand)
    val v = java.lang.Long.numberOfTrailingZeros(cand)
    return findClique(adj, cand and adj[v], chosen or bit, need - 1)
        ?: findClique(adj, cand and bit.inv(), chosen, need)
}

fun main() {
    val rnd = Random(2034)
    var sat = 0; var agree = 0; var mappedBack = 0; var largest = 0
    repeat(200) { t ->
        val vars = 5
        val original = List(6) { IntArray(1 + rnd.nextInt(5)) { (1 + rnd.nextInt(vars)) * (if (rnd.nextBoolean()) 1 else -1) } }
        val (three, allVars) = toThreeSat(original, vars)
        val g = threeSatToIs(three)
        val n = g.size
        val kIs = three.size
        val kVc = n - kIs                                   // vertex cover instance: (g, kVc)
        val h = complement(g)
        val kClique = n - kVc                               // clique instance: (h, kClique)
        largest = maxOf(largest, n)
        if (t == 0) {
            println("first formula: ${original.size} clauses over $vars variables")
            println("  -> 3-SAT: ${three.size} clauses over $allVars variables")
            println("  -> independent set: $n vertices, k = $kIs")
            println("  -> vertex cover: the same graph, k = $kVc")
            println("  -> clique: the complement graph, k = $kClique")
        }
        val truth = bruteForceSat(original, vars)
        val all = (1L shl n) - 1
        val clique = findClique(h, all, 0L, kClique)
        if (truth) sat++
        if (truth == (clique != null)) agree++
        if (clique != null) {
            val cover = all and clique.inv()                // clique in h -> vertex cover of g
            val independent = all and cover.inv()           // vertex cover of g -> independent set of g
            val lits = three.flatMap { it.toList() }
            val value = BooleanArray(allVars + 1)           // independent set -> 3-SAT assignment
            for (a in 0 until n) if (independent shr a and 1L == 1L && lits[a] > 0) value[lits[a]] = true
            if (satisfies(three, value) && satisfies(original, value.copyOf(vars + 1))) mappedBack++   // drop the y's
        }
    }
    println("200 random formulas (5 variables, 6 clauses of length 1-5):")
    println("  satisfiable by brute force: $sat")
    println("  clique of size k found exactly when satisfiable: $agree of 200")
    println("  cliques that map back to assignments satisfying the original: $mappedBack of $sat")
    println("  largest graph built: $largest vertices")
}
