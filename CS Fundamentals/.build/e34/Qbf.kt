import java.util.Random

// A quantified formula ∃x1 ∀x2 ∃x3 … φ, with φ in CNF (literals +v / -v).
// Odd-numbered variables are "there exists" (Alice's moves), even ones "for all" (Bob's replies).
class Qbf(val vars: Int, val clauses: List<IntArray>) {
    var calls = 0L
    var deepest = 0

    fun eval(value: BooleanArray, v: Int, depth: Int): Boolean {
        calls++
        deepest = maxOf(deepest, depth)
        if (v > vars) return clauses.all { c -> c.any { (it > 0) == value[Math.abs(it)] } }
        val results = listOf(false, true).map { b -> value[v] = b; eval(value, v + 1, depth + 1) }   // try both
        return if (v % 2 == 1) results.any { it } else results.all { it }
    }
}

fun main() {
    val rnd = Random(38)
    println("vars   calls (time)   deepest call (space)   Alice wins?")
    for (n in listOf(4, 8, 12, 16, 20)) {
        val clauses = List(n) { IntArray(3) { (1 + rnd.nextInt(n)) * (if (rnd.nextBoolean()) 1 else -1) } }
        val q = Qbf(n, clauses)
        val wins = q.eval(BooleanArray(n + 1), 1, 1)
        println("%4d %14d %22d   %s".format(n, q.calls, q.deepest, wins))
    }
}
