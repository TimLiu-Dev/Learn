data class RrResult(val response: List<Int>, val turnaround: List<Int>)

fun roundRobin(lengths: List<Int>, quantum: Int): RrResult {
    val left = lengths.toMutableList()
    val firstRun = MutableList(lengths.size) { -1 }
    val completion = MutableList(lengths.size) { 0 }
    val runQueue = ArrayDeque(lengths.indices.toList())
    var t = 0
    while (runQueue.isNotEmpty()) {
        val job = runQueue.removeFirst()
        if (firstRun[job] < 0) firstRun[job] = t
        t += quantum                              // charges a whole slice even when the job needs less
        left[job] -= quantum
        if (left[job] > 0) runQueue.addLast(job) else completion[job] = t
    }
    return RrResult(firstRun, completion)
}
