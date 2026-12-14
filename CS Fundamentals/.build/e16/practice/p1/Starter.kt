// Every job arrives at t = 0. Job i needs lengths[i] ticks of CPU (always at least 1).
data class RrResult(val response: List<Int>, val turnaround: List<Int>)

fun roundRobin(lengths: List<Int>, quantum: Int): RrResult {
    TODO("give jobs turns of at most `quantum` ticks, using an ArrayDeque of job indexes as the run queue")
}
