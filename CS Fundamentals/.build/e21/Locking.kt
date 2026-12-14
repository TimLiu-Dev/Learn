// Two-phase locking on a tiny key-value store, driven step by step from one thread.
enum class Mode { S, X }

sealed interface Op
data class R(val key: String) : Op                                   // read (takes S)
data class W(val key: String, val f: (Map<String, Int>) -> Int) : Op  // write (takes X); f sees this tx's reads
data class U(val key: String) : Op                                   // unlock early: NOT strict
data object C : Op                                                   // commit

class Tx(val id: Int, val ops: List<Op>) {
    var pc = 0; var state = "active"; var shrinking = false
    val seen = mutableMapOf<String, Int>()            // values this tx read
    val undo = mutableMapOf<String, Int>()            // before-images, for abort
    val readFrom = mutableSetOf<Int>()                // uncommitted writers it read from
}

class LockingDb(init: Map<String, Int>) {
    val data = init.toMutableMap()
    private val locks = mutableMapOf<String, MutableMap<Int, Mode>>()   // key -> (tx -> mode)
    private val waitsFor = mutableMapOf<Int, Set<Int>>()                 // tx -> txs it waits for
    private val dirtyBy = mutableMapOf<String, Int>()                    // key -> uncommitted writer
    val txs = mutableMapOf<Int, Tx>()

    // Grant if compatible: S with S only; X with nobody else. Upgrading S -> X needs to be the sole holder.
    private fun lock(t: Tx, key: String, mode: Mode): Boolean {
        val holders = locks.getOrPut(key) { mutableMapOf() }
        if (holders[t.id] == Mode.X || holders[t.id] == mode) return true
        val others = holders.filterKeys { it != t.id }
        val blockers = if (mode == Mode.S) others.filterValues { it == Mode.X }.keys else others.keys
        if (blockers.isNotEmpty()) { waitsFor[t.id] = blockers; return false }
        check(!t.shrinking) { "T${t.id} broke 2PL: a new lock after releasing one" }
        waitsFor.remove(t.id); holders[t.id] = mode
        return true
    }

    private fun unlock(t: Tx, key: String) { locks[key]?.remove(t.id); t.shrinking = true }
    private fun releaseAll(t: Tx) { locks.values.forEach { it.remove(t.id) }; waitsFor.remove(t.id) }

    // Depth-first search in the waits-for graph (L21): a path from t back to t is a deadlock.
    private fun cycleFrom(start: Int): List<Int>? {
        fun dfs(n: Int, path: List<Int>): List<Int>? {
            for (m in waitsFor[n].orEmpty()) {
                if (m == start) return path
                if (m !in path) dfs(m, path + m)?.let { return it }
            }
            return null
        }
        return dfs(start, listOf(start))
    }

    fun abort(t: Tx, why: String) {
        t.undo.forEach { (k, v) -> data[k] = v; dirtyBy.remove(k) }       // restore before-images
        releaseAll(t); t.state = "aborted"
        println("     T${t.id} ABORTED ($why)")
        txs.values.filter { it.state == "active" && t.id in it.readFrom }  // it read our dirty data
            .forEach { abort(it, "cascading: read T${t.id}'s uncommitted write") }
    }

    fun step(t: Tx) {
        when (val op = t.ops[t.pc]) {
            is R -> if (lock(t, op.key, Mode.S)) {
                dirtyBy[op.key]?.takeIf { it != t.id }?.let { t.readFrom += it }
                t.seen[op.key] = data.getValue(op.key)
                println("T${t.id}  R(${op.key}) = ${data[op.key]}"); t.pc++
            } else blocked(t, "R(${op.key})")
            is W -> if (lock(t, op.key, Mode.X)) {
                t.undo.putIfAbsent(op.key, data.getValue(op.key))
                data[op.key] = op.f(t.seen); dirtyBy[op.key] = t.id
                println("T${t.id}  W(${op.key}) = ${data[op.key]}"); t.pc++
            } else blocked(t, "W(${op.key})")
            is U -> { unlock(t, op.key); println("T${t.id}  unlock ${op.key}  (still uncommitted)"); t.pc++ }
            C -> { t.undo.keys.forEach { dirtyBy.remove(it) }; releaseAll(t); t.state = "committed"
                   println("T${t.id}  COMMIT, locks released") }
        }
    }

    private fun blocked(t: Tx, what: String) {
        println("T${t.id}  $what waits for ${waitsFor[t.id]!!.joinToString { "T$it" }}")
        val cycle = cycleFrom(t.id) ?: return
        val victim = cycle.max()                                          // youngest = highest id
        println("     deadlock: ${(cycle + cycle[0]).joinToString(" -> ") { "T$it" }}; victim T$victim")
        abort(txs.getValue(victim), "deadlock victim")
    }

    // Run the given order of turns; then let whoever is left finish, round-robin.
    fun run(vararg ts: Tx, turns: List<Int>) {
        ts.forEach { txs[it.id] = it }
        for (id in turns + List(20) { ts.map { it.id } }.flatten()) {
            val t = txs.getValue(id)
            if (t.state == "active") step(t)
        }
        println("  final: $data   " + ts.joinToString { "T${it.id} ${it.state}" } + "\n")
    }
}

fun main() {
    println("1. Two increments of the same key")
    LockingDb(mapOf("a" to 100)).run(
        Tx(1, listOf(R("a"), W("a") { it.getValue("a") + 1 }, C)),
        Tx(2, listOf(R("a"), W("a") { it.getValue("a") + 1 }, C)),
        turns = listOf(1, 2, 1, 2))

    println("2. Doctors on call: each goes off call only if both are on call")
    val goOff = { me: String -> listOf(R("alice"), R("bob"), W(me) { if (it.getValue("alice") + it.getValue("bob") == 2) 0 else 1 }, C) }
    LockingDb(mapOf("alice" to 1, "bob" to 1)).run(Tx(1, goOff("alice")), Tx(2, goOff("bob")), turns = listOf(1, 2, 1, 2, 1, 2))

    println("3. Not strict: T1 unlocks before it ends, then fails")
    val db = LockingDb(mapOf("a" to 100))
    val t1 = Tx(1, listOf(W("a") { 50 }, U("a"), C))
    val t2 = Tx(2, listOf(R("a"), C))
    db.txs[1] = t1; db.txs[2] = t2
    db.step(t1); db.step(t1); db.step(t2)
    db.abort(t1, "application error")
    println("  final: ${db.data}   T1 ${t1.state}, T2 ${t2.state}")
}
