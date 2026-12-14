// Greedy first fit: each person takes their first free job and nobody ever moves.
fun maxMatching(left: Int, right: Int, edges: List<Pair<Int, Int>>): IntArray {
    val canDo = List(left) { p -> edges.filter { it.first == p }.map { it.second } }
    val job = IntArray(left) { -1 }
    val holder = IntArray(right) { -1 }
    for (p in 0 until left) {
        val j = canDo[p].firstOrNull { holder[it] == -1 } ?: continue
        holder[j] = p
        job[p] = j
    }
    return job
}
