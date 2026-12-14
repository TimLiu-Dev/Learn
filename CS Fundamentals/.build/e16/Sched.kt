// Four schedulers on one simulated CPU, one tick = one time unit.
data class Job(val name: String, val arrival: Int, val length: Int)

sealed interface Policy
data object Fifo : Policy
data object Sjf : Policy                  // shortest job first, never preempts
data object Stcf : Policy                 // shortest time-to-completion first, preempts
data class Rr(val quantum: Int) : Policy

data class Result(val job: Job, val firstRun: Int, val completion: Int) {
    val turnaround get() = completion - job.arrival
    val response get() = firstRun - job.arrival
}

fun simulate(jobs: List<Job>, policy: Policy): Pair<List<Result>, String> {
    val left = jobs.associateWith { it.length }.toMutableMap()
    val first = mutableMapOf<Job, Int>()
    val done = mutableMapOf<Job, Int>()
    val ready = mutableListOf<Job>()          // the run queue, in arrival order
    val timeline = StringBuilder()
    var current: Job? = null
    var slice = 0
    var t = 0
    while (done.size < jobs.size) {
        ready += jobs.filter { it.arrival == t }
        if (policy is Rr && current != null && slice == policy.quantum) {
            ready.remove(current); ready += current      // time slice used up: back of the queue
            current = null
        }
        val next = when (policy) {
            Fifo -> current ?: ready.firstOrNull()
            Sjf -> current ?: ready.minByOrNull { it.length }
            Stcf -> ready.minByOrNull { left.getValue(it) }
            is Rr -> current ?: ready.firstOrNull()
        }
        if (next == null) { t++; continue }                // nothing ready: the CPU idles
        if (next != current) { timeline.append(" ${next.name}@$t"); slice = 0 }
        current = next
        first.putIfAbsent(next, t)
        left[next] = left.getValue(next) - 1
        t++; slice++
        if (left.getValue(next) == 0) { done[next] = t; ready.remove(next); current = null }
    }
    return jobs.map { Result(it, first.getValue(it), done.getValue(it)) } to timeline.toString().trim()
}

fun label(p: Policy) = when (p) { Fifo -> "FIFO"; Sjf -> "SJF"; Stcf -> "STCF"; is Rr -> "RR q=${p.quantum}" }

fun report(title: String, jobs: List<Job>, policies: List<Policy>) {
    println("== $title")
    for (p in policies) {
        val (results, timeline) = simulate(jobs, p)
        val ta = results.map { it.turnaround }.average()
        val rs = results.map { it.response }.average()
        val shown = timeline.split(" ").let { if (it.size > 6) it.take(6) + "…" else it }.joinToString(" ")
        println("%-6s turnaround %6.2f  response %6.2f   %s".format(label(p), ta, rs, shown))
    }
}

fun main() {
    val big = listOf(Job("A", 0, 100), Job("B", 0, 10), Job("C", 0, 10))
    report("A=100 B=10 C=10, all arrive at 0", big, listOf(Fifo, Sjf))
    val late = listOf(Job("A", 0, 100), Job("B", 10, 10), Job("C", 10, 10))
    report("same jobs, B and C arrive at 10", late, listOf(Sjf, Stcf))
    val three = listOf(Job("A", 0, 5), Job("B", 0, 5), Job("C", 0, 5))
    report("three 5-tick jobs", three, listOf(Sjf, Rr(1)))
}
