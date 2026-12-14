import kotlin.random.Random

// A transactional key-value store with an isolation switch, and a randomized hunt for anomalies.
enum class Level { TWO_PL, SI, SSI }

sealed interface Res
data class Ok(val value: Int = 0) : Res
data object Wait : Res
data object Aborted : Res

class Tx(val id: Int, val start: Long) {
    var state = "active"; var commitTs = Long.MAX_VALUE
    val reads = mutableSetOf<String>(); val writes = mutableMapOf<String, Int>()   // SI: private writes
    val undo = mutableMapOf<String, Int>()                                         // 2PL: before-images
}

class TxKv(init: Map<String, Int>, val level: Level) {
    private var clock = 1L
    private val txs = mutableListOf<Tx>()
    private val chains = init.mapValues { mutableListOf(it.value to 1L) }.toMutableMap()   // SI: (value, commit ts)
    private val data = init.toMutableMap()                                                // 2PL: one version
    private val locks = mutableMapOf<String, MutableMap<Int, Boolean>>()                  // key -> (tx -> exclusive?)
    private val waitsFor = mutableMapOf<Int, Set<Int>>()

    fun begin() = Tx(txs.size + 1, clock).also { txs += it }
    fun value(k: String) = if (level == Level.TWO_PL) data.getValue(k) else chains.getValue(k).last().first

    fun read(t: Tx, k: String): Res {
        if (t.state == "aborted") return Aborted
        if (level == Level.TWO_PL) return if (lock(t, k, false)) Ok(data.getValue(k)) else blocked(t)
        t.reads += k
        return Ok(t.writes[k] ?: chains.getValue(k).last { it.second <= t.start }.first)
    }

    fun write(t: Tx, k: String, v: Int): Res {
        if (t.state == "aborted") return Aborted
        if (level == Level.TWO_PL) {
            if (!lock(t, k, true)) return blocked(t)
            t.undo.putIfAbsent(k, data.getValue(k)); data[k] = v
        } else t.writes[k] = v
        return Ok()
    }

    fun commit(t: Tx): Res {
        if (t.state == "aborted") return Aborted
        if (level == Level.TWO_PL) { release(t); t.state = "committed"; return Ok() }   // strict: locks held until now
        if (t.writes.keys.any { k -> chains.getValue(k).last().second > t.start }) return abort(t)   // first committer wins
        if (level == Level.SSI && dangerous(t)) return abort(t)
        t.commitTs = ++clock; t.state = "committed"
        t.writes.forEach { (k, v) -> chains.getValue(k) += v to t.commitTs }
        return Ok()
    }

    // ---- 2PL: shared/exclusive locks, waits-for graph, youngest victim ----
    private fun lock(t: Tx, k: String, exclusive: Boolean): Boolean {
        val holders = locks.getOrPut(k) { mutableMapOf() }
        if (holders[t.id] == true || holders[t.id] == exclusive) return true
        val blockers = holders.filter { (id, x) -> id != t.id && (exclusive || x) }.keys
        if (blockers.isNotEmpty()) { waitsFor[t.id] = blockers; return false }
        waitsFor.remove(t.id); holders[t.id] = exclusive
        return true
    }
    private fun release(t: Tx) { locks.values.forEach { it.remove(t.id) }; waitsFor.remove(t.id) }
    private fun blocked(t: Tx): Res {
        fun path(n: Int, seen: Set<Int>): List<Int>? = waitsFor[n].orEmpty().firstNotNullOfOrNull { m ->
            if (m == t.id) listOf(n) else if (m in seen) null else path(m, seen + m)?.let { listOf(n) + it } }
        val cycle = path(t.id, setOf(t.id)) ?: return Wait
        val victim = txs[cycle.max() - 1]
        victim.undo.forEach { (k, v) -> data[k] = v }
        release(victim); victim.state = "aborted"
        return if (victim === t) Aborted else Wait
    }

    // ---- SSI: abort t if it would complete a dangerous structure of two rw-antidependencies ----
    private fun concurrent(a: Tx, b: Tx) = a !== b && a.state != "aborted" && b.state != "aborted" &&
        a.start < b.commitTs && b.start < a.commitTs
    private fun rw(a: Tx, b: Tx) = concurrent(a, b) && a.reads.any { it in b.writes }
    private fun dangerous(t: Tx): Boolean {
        val others = txs.filter { concurrent(it, t) }
        if (others.any { rw(it, t) } && others.any { rw(t, it) }) return true            // t is the pivot
        return others.filter { it.state == "committed" }.any { b ->                     // a committed pivot beside t
            (rw(t, b) && txs.any { rw(b, it) }) || (rw(b, t) && txs.any { rw(it, b) }) }
    }
    private fun abort(t: Tx): Res { t.state = "aborted"; return Aborted }
}

// ---------- the workload: each program is correct when run alone ----------
class Step(val name: String, val run: (TxKv, Tx, MutableMap<String, Int>) -> Res)
fun rd(k: String) = Step("r($k)") { db, t, m -> db.read(t, k).also { if (it is Ok) m[k] = it.value } }
fun wr(k: String, f: (Map<String, Int>) -> Int?) = Step("w($k)") { db, t, m -> f(m)?.let { db.write(t, k, it) } ?: Ok() }
val done = Step("commit") { db, t, _ -> db.commit(t) }

fun goOffCall(a: String, b: String, me: String) = listOf(rd(a), rd(b), wr(me) { if (it.getValue(a) + it.getValue(b) >= 2) 0 else null }, done)
fun goOnCall(me: String) = listOf(wr(me) { 1 }, done)
fun transfer(x: String, y: String) = listOf(rd(x), rd(y), wr(x) { it.getValue(x) - 1 }, wr(y) { it.getValue(y) + 1 }, done)

val INIT = mapOf("a1" to 1, "b1" to 1, "a2" to 1, "b2" to 1, "x" to 10, "y" to 10, "z" to 10)
val PAIRS = listOf("a1" to "b1", "a2" to "b2")

fun randomProgram(r: Random): List<Step> = when (r.nextInt(3)) {
    0 -> PAIRS[r.nextInt(2)].let { (a, b) -> goOffCall(a, b, if (r.nextBoolean()) a else b) }
    1 -> goOnCall(INIT.keys.take(4).random(r))
    else -> listOf("x", "y", "z").shuffled(r).let { transfer(it[0], it[1]) }
}

data class Stats(var runs: Int = 0, var commits: Int = 0, var aborts: Int = 0, var writeSkew: Int = 0,
                 var lostMoney: Int = 0, var example: String? = null)

fun hunt(level: Level, runs: Int, seed: Int): Stats {
    val r = Random(seed); val s = Stats()
    repeat(runs) {
        val db = TxKv(INIT, level)
        val progs = List(4) { randomProgram(r) }
        val txs = progs.map { db.begin() }
        val pc = IntArray(4); val mem = List(4) { mutableMapOf<String, Int>() }
        var steps = 0; val log = mutableListOf<String>()
        while (txs.any { it.state == "active" } && steps++ < 1000) {
            val i = txs.indices.filter { txs[it].state == "active" }.random(r)          // random interleaving
            val step = progs[i][pc[i]]
            when (val res = step.run(db, txs[i], mem[i])) {
                is Ok -> { log += "T${i + 1} ${step.name}" + if (step.name.startsWith("r")) "=${res.value}" else ""; pc[i]++ }
                Aborted -> log += "T${i + 1} ABORTED"
                Wait -> {}
            }
        }
        check(txs.none { it.state == "active" }) { "stuck" }
        s.runs++; s.commits += txs.count { it.state == "committed" }; s.aborts += txs.count { it.state == "aborted" }
        if (PAIRS.any { (a, b) -> db.value(a) + db.value(b) < 1 }) {                    // nobody on call
            s.writeSkew++
            if (s.example == null) s.example = log.joinToString("\n  ") + "\n  final: " + INIT.keys.take(4).associateWith { db.value(it) }
        }
        if (listOf("x", "y", "z").sumOf { db.value(it) } != 30) s.lostMoney++            // money created or lost
    }
    return s
}

fun main() {
    val examples = mutableListOf<String>()
    println("level    runs  commits  aborts  write-skew runs  lost-money runs")
    for (level in Level.entries) {
        val s = hunt(level, runs = 5_000, seed = 2026)
        println("%-7s %5d %8d %7d %16d %16d".format(level, s.runs, s.commits, s.aborts, s.writeSkew, s.lostMoney))
        if (s.example != null) examples += "first $level anomaly:\n  ${s.example}"
    }
    examples.forEach { println("\n$it") }
}
