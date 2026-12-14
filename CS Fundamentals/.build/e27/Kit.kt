// The final: a fuzzing harness and a model checker in one kit.
//  1. Fuzz Calc's optimising pipeline until the seeded crash turns up, minimise it, keep it as a regression test.
//  2. Model-check a lease-based lock, without and with fencing tokens (L57), and print the shortest counterexample.
import java.util.Random

// ---------- 1. Fuzzing ----------
fun target(src: String): String = try { compiled(src) } catch (e: Throwable) { "CRASH " + e.javaClass.simpleName }

fun kind(outcome: String) = when {
    outcome.startsWith("CRASH") -> outcome
    outcome.startsWith("CalcError") -> outcome.substringBefore(" at ").replace(Regex("'[^']*'"), "'?'")
    else -> "value"
}

fun mutate(s: String, rnd: Random): String {
    val b = StringBuilder(s)
    val alphabet = "0123456789 +-*/%^()"
    when (rnd.nextInt(4)) {
        0 -> if (b.isNotEmpty()) b.setCharAt(rnd.nextInt(b.length), alphabet[rnd.nextInt(alphabet.length)])
        1 -> b.insert(rnd.nextInt(b.length + 1), alphabet[rnd.nextInt(alphabet.length)])
        2 -> if (b.isNotEmpty()) b.deleteCharAt(rnd.nextInt(b.length))
        else -> if (b.isNotEmpty()) { val i = rnd.nextInt(b.length); b.insert(rnd.nextInt(b.length + 1), b.substring(i, minOf(b.length, i + 4))) }
    }
    return b.toString()
}

fun fuzzUntilCrash(seeds: List<String>, seed: Long, budget: Int): Pair<String, Int>? {
    val rnd = Random(seed); val corpus = seeds.toMutableList(); val seen = seeds.map { kind(target(it)) }.toMutableSet()
    for (i in 1..budget) {
        val input = mutate(corpus[rnd.nextInt(corpus.size)], rnd)
        val k = kind(target(input))
        if (k.startsWith("CRASH")) return input to i
        if (seen.add(k)) corpus += input                     // a new kind of result: keep the input
    }
    return null
}

fun ddmin(input: String, fails: (String) -> Boolean): String {
    var s = input; var n = 2
    while (s.length >= 2) {
        val chunk = (s.length + n - 1) / n
        val smaller = (0 until s.length step chunk).map { s.removeRange(it, minOf(s.length, it + chunk)) }.firstOrNull(fails)
        if (smaller != null) { s = smaller; n = maxOf(n - 1, 2) }
        else if (chunk == 1) break
        else n = minOf(n * 2, s.length)
    }
    return s
}

// ---------- 2. Model checking ----------
data class Move<S>(val action: String, val state: S)

fun <S> shortestViolation(init: S, next: (S) -> List<Move<S>>, ok: (S) -> Boolean): Pair<Int, List<Move<S>>?> {
    val parent = HashMap<S, Move<S>?>(); val queue = ArrayDeque(listOf(init)); parent[init] = null
    while (queue.isNotEmpty()) {
        val s = queue.removeFirst()
        if (!ok(s)) {
            val trace = ArrayList<Move<S>>(); var cur = s
            while (true) { val how = parent[cur] ?: break; trace += Move(how.action, cur); cur = how.state }
            return parent.size to (trace + Move("start", init)).reversed()
        }
        for (m in next(s)) if (m.state !in parent) { parent[m.state] = Move(m.action, s); queue += m.state }
    }
    return parent.size to null
}

// A lock server grants leases with increasing tokens; a lease can expire at any moment (the holder
// may be paused in GC and not know). Storage remembers the largest token it accepted.
data class Lease(val holder: Int, val issued: Int, val pc: List<String>, val token: List<Int>, val storageMax: Int, val stale: Boolean) {
    override fun toString() = "holder=${if (holder < 0) "none" else "c$holder"} pc=$pc tokens=$token storage max=$storageMax"
}

const val MAX_TOKENS = 3                                     // bound the model: at most 3 leases ever

fun leaseNext(s: Lease, fencing: Boolean): List<Move<Lease>> {
    val out = mutableListOf<Move<Lease>>()
    if (s.holder >= 0) out += Move("lease of c${s.holder} expires", s.copy(holder = -1))
    for (c in 0..1) {
        fun pc(to: String) = s.pc.toMutableList().also { it[c] = to }
        when (s.pc[c]) {
            "idle" -> if (s.holder < 0 && s.issued < MAX_TOKENS) out += Move("c$c acquires, token ${s.issued + 1}",
                s.copy(holder = c, issued = s.issued + 1, pc = pc("holding"), token = s.token.toMutableList().also { it[c] = s.issued + 1 }))
            "holding" -> {
                val t = s.token[c]
                out += if (fencing && t < s.storageMax) Move("c$c writes with token $t: rejected", s.copy(pc = pc("idle")))
                       else Move("c$c writes with token $t", s.copy(pc = pc("wrote"), storageMax = maxOf(s.storageMax, t), stale = s.stale || t < s.storageMax))
            }
            "wrote" -> out += Move("c$c releases", s.copy(pc = pc("idle"), holder = if (s.holder == c) -1 else s.holder))
        }
    }
    return out
}

fun main() {
    val seeds = listOf("1 + 2 * 3", "2 ^ 3 ^ 2", "(7 % 4) / 2", "-2 ^ 2", "8 - 3 - 2")
    val (crash, at) = fuzzUntilCrash(seeds, seed = 14, budget = 100_000) ?: error("no crash found")
    println("fuzzing found ${target(crash)} after $at inputs: \"$crash\"")
    val small = ddmin(crash) { target(it).startsWith("CRASH") }
    println("minimised: \"$small\"")
    for (bug in listOf(true, false)) {
        Seeded.pow2Table = bug
        println("regression \"$small\" with the seeded bug ${if (bug) "in" else "fixed"}: ${target(small)} (interpreter says ${interpreted(small)})")
    }

    val init = Lease(-1, 0, listOf("idle", "idle"), listOf(0, 0), 0, false)
    for (fencing in listOf(false, true)) {
        val (states, trace) = shortestViolation(init, { leaseNext(it, fencing) }) { !it.stale }
        val name = if (fencing) "lease lock with fencing" else "lease lock without fencing"
        if (trace == null) { println("$name: $states states, no stale write is ever accepted"); continue }
        println("$name: a stale write is accepted; shortest counterexample, ${trace.size - 1} steps:")
        trace.forEachIndexed { i, m -> println("  %d. %-30s %s".format(i, m.action, m.state)) }
    }
}
