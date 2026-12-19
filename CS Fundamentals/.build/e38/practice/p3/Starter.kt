data class Op(val dest: String, val srcs: List<String>, val latency: Int)

fun dataflowCycles(prog: List<Op>): Int {
    val ready = mutableMapOf<String, Int>()              // register -> cycle its value is ready
    TODO("start = latest ready time of the srcs; ready[dest] = start + latency; return the max")
}

fun inOrderCycles(prog: List<Op>): Int {
    TODO("like dataflowCycles, but each start is also at least the previous start + 1")
}
