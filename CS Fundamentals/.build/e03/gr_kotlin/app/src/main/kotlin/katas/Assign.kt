package katas

// Edmonds–Karp max flow on a capacity matrix.
class FlowNetwork(val n: Int) {
    private val cap = Array(n) { IntArray(n) }          // residual capacities
    private val original = Array(n) { IntArray(n) }

    fun add(u: Int, v: Int, c: Int) { cap[u][v] += c; original[u][v] += c }

    fun flowOn(u: Int, v: Int) = maxOf(0, original[u][v] - cap[u][v])

    fun maxFlow(s: Int, t: Int): Int {
        var flow = 0
        while (true) {
            val parent = IntArray(n) { -1 }.also { it[s] = s }
            val queue = ArrayDeque(listOf(s))
            while (queue.isNotEmpty() && parent[t] == -1) {
                val u = queue.removeFirst()
                for (v in 0 until n) if (parent[v] == -1 && cap[u][v] > 0) { parent[v] = u; queue.addLast(v) }
            }
            if (parent[t] == -1) return flow
            var push = Int.MAX_VALUE
            var v = t
            while (v != s) { push = minOf(push, cap[parent[v]][v]); v = parent[v] }
            v = t
            while (v != s) { cap[parent[v]][v] -= push; cap[v][parent[v]] += push; v = parent[v] }
            flow += push
        }
    }

    // After maxFlow: what s can still reach. Edges leaving this set form a minimum cut.
    fun sourceSide(s: Int): Set<Int> {
        val seen = mutableSetOf(s)
        val queue = ArrayDeque(listOf(s))
        while (queue.isNotEmpty()) {
            val u = queue.removeFirst()
            for (v in 0 until n) if (cap[u][v] > 0 && seen.add(v)) queue.addLast(v)
        }
        return seen
    }
}

// Who does what: a maximum matching of people to jobs they can do, via unit-capacity max flow.
fun assign(canDo: Map<String, List<String>>): Map<String, String> {
    val people = canDo.keys.toList()
    val jobs = canDo.values.flatten().distinct()
    val s = 0; val t = 1 + people.size + jobs.size
    val net = FlowNetwork(t + 1)
    people.forEachIndexed { i, p ->
        net.add(s, 1 + i, 1)
        for (j in canDo.getValue(p)) net.add(1 + i, 1 + people.size + jobs.indexOf(j), 1)
    }
    jobs.indices.forEach { net.add(1 + people.size + it, t, 1) }
    net.maxFlow(s, t)
    return people.withIndex().mapNotNull { (i, p) ->
        jobs.indices.firstOrNull { net.flowOn(1 + i, 1 + people.size + it) == 1 }?.let { p to jobs[it] }
    }.toMap()
}
