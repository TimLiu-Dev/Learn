// job[p] for each person p, or -1. Edges are (person, job).
fun maxMatching(left: Int, right: Int, edges: List<Pair<Int, Int>>): IntArray {
    val canDo = List(left) { p -> edges.filter { it.first == p }.map { it.second } }
    val job = IntArray(left) { -1 }
    val holder = IntArray(right) { -1 }          // holder[j] = the person doing job j, or -1
    TODO("for each person: a DFS that takes a free job, or asks the job's holder to move (once per job per search)")
}
