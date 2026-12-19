data class Op(val dest: String, val srcs: List<String>, val latency: Int)

fun dataflowCycles(prog: List<Op>): Int {
    val ready = mutableMapOf<String, Int>()              // register -> cycle its value is ready
    var last = 0
    for (op in prog) {
        val start = op.srcs.maxOfOrNull { ready[it] ?: 0 } ?: 0
        ready[op.dest] = start + op.latency
        last = start + op.latency                        // keeps the last op's finish, not the latest
    }
    return last
}

fun inOrderCycles(prog: List<Op>): Int {
    val ready = mutableMapOf<String, Int>()
    var last = 0
    var prevStart = -1
    for (op in prog) {
        val start = maxOf(prevStart + 1, op.srcs.maxOfOrNull { ready[it] ?: 0 } ?: 0)
        ready[op.dest] = start + op.latency
        last = maxOf(last, start + op.latency)
        prevStart = start
    }
    return last
}
