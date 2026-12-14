// A tiny explicit-state model checker: breadth-first search over every state a protocol can reach,
// checking an invariant in each. BFS means the first violation found has the shortest trace.

data class Step<S>(val action: String, val state: S)

class Result<S>(val explored: Int, val trace: List<Step<S>>?)     // trace == null: invariant holds everywhere

fun <S> modelCheck(init: S, next: (S) -> List<Step<S>>, invariant: (S) -> Boolean): Result<S> {
    val parent = HashMap<S, Step<S>?>()                    // state -> (action, previous state), first time seen
    val queue = ArrayDeque<S>()
    parent[init] = null; queue.add(init)
    while (queue.isNotEmpty()) {
        val s = queue.removeFirst()
        if (!invariant(s)) {                                // walk the parents back to the start
            val trace = ArrayList<Step<S>>()
            var cur = s
            while (true) { val how = parent[cur] ?: break; trace += Step(how.action, cur); cur = how.state }
            trace += Step("start", init)
            return Result(parent.size, trace.reversed())
        }
        for (step in next(s)) if (step.state !in parent) { parent[step.state] = Step(step.action, s); queue.add(step.state) }
    }
    return Result(parent.size, null)
}
// Model 1: a lock that is just a boolean flag. Each process: wait until the flag is false, set it,
// use the shared resource, clear it. Reading and setting the flag are separate steps.
data class Flag(val pc: List<String>, val flag: Boolean) {
    override fun toString() = "p0=${pc[0]} p1=${pc[1]} flag=$flag"
}

fun flagNext(s: Flag): List<Step<Flag>> = (0..1).flatMap { p ->
    fun go(to: String, flag: Boolean = s.flag) = Flag(s.pc.toMutableList().also { it[p] = to }, flag)
    when (s.pc[p]) {
        "idle" -> if (!s.flag) listOf(Step("p$p sees flag false", go("set"))) else emptyList()
        "set" -> listOf(Step("p$p sets flag", go("cs", flag = true)))
        else -> listOf(Step("p$p leaves, clears flag", go("idle", flag = false)))
    }
}

// Model 2: Peterson's algorithm. Raise your own flag, give the other process the turn, then wait
// until the other's flag is down or it's your turn.
data class Peterson(val pc: List<String>, val flags: List<Boolean>, val turn: Int) {
    override fun toString() = "p0=${pc[0]} p1=${pc[1]} flags=$flags turn=$turn"
}

fun petersonNext(s: Peterson): List<Step<Peterson>> = (0..1).flatMap { p ->
    val other = 1 - p
    fun go(to: String, flags: List<Boolean> = s.flags, turn: Int = s.turn) =
        Peterson(s.pc.toMutableList().also { it[p] = to }, flags, turn)
    fun flag(v: Boolean) = s.flags.toMutableList().also { it[p] = v }
    when (s.pc[p]) {
        "idle" -> listOf(Step("p$p raises flag", go("turn", flags = flag(true))))
        "turn" -> listOf(Step("p$p gives turn to p$other", go("wait", turn = other)))
        "wait" -> if (!s.flags[other] || s.turn == p) listOf(Step("p$p enters", go("cs"))) else emptyList()
        else -> listOf(Step("p$p leaves, lowers flag", go("idle", flags = flag(false))))
    }
}

fun <S> report(name: String, r: Result<S>) {
    if (r.trace == null) { println("$name: ${r.explored} states, mutual exclusion holds in all of them"); return }
    println("$name: violated after discovering ${r.explored} states; shortest counterexample, ${r.trace.size - 1} steps:")
    r.trace.forEachIndexed { i, st -> println("  %d. %-26s %s".format(i, st.action, st.state)) }
}

fun main() {
    val bothInside = { pc: List<String> -> pc[0] == "cs" && pc[1] == "cs" }
    report("flag lock", modelCheck(Flag(listOf("idle", "idle"), false), ::flagNext) { !bothInside(it.pc) })
    report("Peterson", modelCheck(Peterson(listOf("idle", "idle"), listOf(false, false), 0), ::petersonNext) { !bothInside(it.pc) })
}
