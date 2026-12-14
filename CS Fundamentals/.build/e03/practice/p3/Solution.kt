// job[p] for each person p, or -1. Edges are (person, job).
fun maxMatching(left: Int, right: Int, edges: List<Pair<Int, Int>>): IntArray {
    val canDo = List(left) { p -> edges.filter { it.first == p }.map { it.second } }
    val job = IntArray(left) { -1 }
    val holder = IntArray(right) { -1 }          // holder[j] = the person doing job j, or -1

    // Find an augmenting path from person p: true if p ends up with a job.
    fun tryAssign(p: Int, tried: BooleanArray): Boolean {
        for (j in canDo[p]) {
            if (tried[j]) continue
            tried[j] = true                      // each job at most once per search, like BFS's visited set
            if (holder[j] == -1 || tryAssign(holder[j], tried)) {
                holder[j] = p                    // flip the path: p takes j, the old holder moved on
                job[p] = j
                return true
            }
        }
        return false
    }
    for (p in 0 until left) tryAssign(p, BooleanArray(right))
    return job
}
