// Every job arrives at t = 0. Job i needs lengths[i] ticks of CPU (always at least 1).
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
        val run = minOf(quantum, left[job])      // a job that finishes early gives the CPU back early
        t += run
        left[job] -= run
        if (left[job] > 0) runQueue.addLast(job) else completion[job] = t
    }
    return RrResult(firstRun, completion)        // arrival is 0, so these are the times themselves
}
