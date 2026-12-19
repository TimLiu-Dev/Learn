import java.util.Random

// SAT -> 3-SAT. Literals are +v / -v. Short clauses repeat a literal; a long clause
// (l1 ∨ … ∨ lk) becomes (l1 ∨ l2 ∨ y1) ∧ (¬y1 ∨ l3 ∨ y2) ∧ … ∧ (¬y(k-3) ∨ l(k-1) ∨ lk) with fresh y's.
fun toThreeSat(clauses: List<IntArray>, vars: Int): Pair<List<IntArray>, Int> {
    val out = mutableListOf<IntArray>()
    var next = vars                                      // fresh variables are numbered after the old ones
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

fun satisfies(clauses: List<IntArray>, value: BooleanArray) = clauses.all { c -> c.any { (it > 0) == value[Math.abs(it)] } }

fun firstSolution(clauses: List<IntArray>, vars: Int): BooleanArray? {
    for (m in 0 until (1 shl vars)) {
        val value = BooleanArray(vars + 1) { v -> v > 0 && m shr (v - 1) and 1 == 1 }
        if (satisfies(clauses, value)) return value
    }
    return null
}

fun main() {
    val name = { v: Int, n: Int -> if (Math.abs(v) <= n) (if (v > 0) "x$v" else "¬x${-v}") else (if (v > 0) "y${v - n}" else "¬y${-v - n}") }
    val show = { cs: List<IntArray>, n: Int -> cs.joinToString(" ∧ ") { c -> c.joinToString(" ∨ ", "(", ")") { name(it, n) } } }
    for (c in listOf(intArrayOf(1, -2, 3, 4, -5), intArrayOf(2))) {
        println("${show(listOf(c), 5)}  becomes  ${show(toThreeSat(listOf(c), 5).first, 5)}")
    }
    val rnd = Random(37)
    var sat = 0; var agree = 0; var restricts = 0
    repeat(200) {
        val clauses = List(6) { IntArray(1 + rnd.nextInt(5)) { (1 + rnd.nextInt(5)) * (if (rnd.nextBoolean()) 1 else -1) } }
        val (three, total) = toThreeSat(clauses, 5)
        val before = firstSolution(clauses, 5)
        val after = firstSolution(three, total)
        if (before != null) sat++
        if ((before != null) == (after != null)) agree++
        if (after != null && satisfies(clauses, after.copyOf(6))) restricts++   // drop the y's, keep x1..x5
    }
    println("200 random formulas, 5 variables, 6 clauses of length 1-5:")
    println("  satisfiable: $sat; same answer after the reduction: $agree of 200")
    println("  3-SAT solutions that still satisfy the original once the y's are dropped: $restricts of $sat")
}
