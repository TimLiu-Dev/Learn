// OsSim: a scheduler + pager simulator with comparison tables.
//   OsSim sched <workload file> [quantum]   lines: name arrival length
//   OsSim page  <reference file> <frames>   page numbers separated by spaces or newlines
//   OsSim test                              hand-computed OSTEP examples
import java.io.File

data class Job(val name: String, val arrival: Int, val length: Int)
data class Metrics(val turnaround: Double, val response: Double)

// policy: FIFO, SJF, STCF or RR
fun schedule(jobs: List<Job>, policy: String, quantum: Int = 1): Metrics {
    val left = jobs.associateWith { it.length }.toMutableMap()
    val first = mutableMapOf<Job, Int>()
    val done = mutableMapOf<Job, Int>()
    val ready = mutableListOf<Job>()
    var current: Job? = null
    var slice = 0
    var t = 0
    while (done.size < jobs.size) {
        ready += jobs.filter { it.arrival == t }
        if (policy == "RR" && current != null && slice == quantum) { ready.remove(current); ready += current; current = null }
        val next = when (policy) {
            "FIFO", "RR" -> current ?: ready.firstOrNull()
            "SJF" -> current ?: ready.minByOrNull { it.length }
            "STCF" -> ready.minByOrNull { left.getValue(it) }
            else -> error("unknown policy $policy")
        }
        if (next == null) { t++; continue }
        if (next != current) slice = 0
        current = next
        first.putIfAbsent(next, t)
        left[next] = left.getValue(next) - 1
        t++; slice++
        if (left.getValue(next) == 0) { done[next] = t; ready.remove(next); current = null }
    }
    return Metrics(jobs.map { done.getValue(it) - it.arrival }.average(),
                   jobs.map { first.getValue(it) - it.arrival }.average())
}

// policy: FIFO, LRU, OPT or CLOCK; returns the number of hits
fun hits(refs: List<Int>, frames: Int, policy: String): Int {
    val mem = mutableListOf<Int>()                  // FIFO: arrival order; LRU: recency order
    val use = mutableMapOf<Int, Boolean>()          // CLOCK's use bits, mem is the circle
    var hand = 0
    var hits = 0
    for ((i, p) in refs.withIndex()) {
        if (p in mem) {
            hits++
            if (policy == "LRU") { mem.remove(p); mem += p }
            use[p] = true
            continue
        }
        if (mem.size < frames) { mem += p; use[p] = true; continue }
        when (policy) {
            "FIFO", "LRU" -> { mem.removeAt(0); mem += p }
            "OPT" -> {
                val future = refs.subList(i + 1, refs.size)
                mem.remove(mem.maxBy { q -> future.indexOf(q).let { if (it < 0) Int.MAX_VALUE else it } }); mem += p
            }
            "CLOCK" -> {
                while (use.getValue(mem[hand])) { use[mem[hand]] = false; hand = (hand + 1) % frames }
                use.remove(mem[hand]); mem[hand] = p; use[p] = true; hand = (hand + 1) % frames
            }
            else -> error("unknown policy $policy")
        }
    }
    return hits
}

fun readJobs(path: String) = File(path).readLines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }
    .map { line -> line.split(Regex("\\s+")).let { Job(it[0], it[1].toInt(), it[2].toInt()) } }

fun readRefs(path: String) = File(path).readText().substringBefore('#').trim().split(Regex("\\s+")).map { it.toInt() }

fun schedTable(jobs: List<Job>, quantum: Int) {
    println("%-8s %14s %14s".format("policy", "avg turnaround", "avg response"))
    for (p in listOf("FIFO", "SJF", "STCF", "RR")) {
        val m = schedule(jobs, p, quantum)
        println("%-8s %14.2f %14.2f".format(if (p == "RR") "RR q=$quantum" else p, m.turnaround, m.response))
    }
}

fun pageTable(refs: List<Int>, frames: Int) {
    println("%-8s %6s %6s %9s".format("policy", "hits", "misses", "hit rate"))
    for (p in listOf("FIFO", "LRU", "OPT", "CLOCK")) {
        val h = hits(refs, frames, p)
        println("%-8s %6d %6d %8.1f%%".format(p, h, refs.size - h, 100.0 * h / refs.size))
    }
}

fun selfTest(): Boolean {
    var ok = true
    fun check(name: String, expected: Any, actual: Any) {
        val pass = expected == actual
        ok = ok && pass
        println((if (pass) "PASS " else "FAIL ") + name + if (pass) "" else ": expected $expected, got $actual")
    }
    fun jobs(vararg spec: Pair<Int, Int>) = spec.mapIndexed { i, (a, l) -> Job("J$i", a, l) }
    fun fmt(m: Metrics) = "%.2f/%.2f".format(m.turnaround, m.response)
    check("ch7 FIFO A=100 B=C=10", "110.00/70.00", fmt(schedule(jobs(0 to 100, 0 to 10, 0 to 10), "FIFO")))
    check("ch7 SJF  A=100 B=C=10", "50.00/10.00", fmt(schedule(jobs(0 to 100, 0 to 10, 0 to 10), "SJF")))
    check("ch7 SJF, B and C late", "103.33/63.33", fmt(schedule(jobs(0 to 100, 10 to 10, 10 to 10), "SJF")))
    check("ch7 STCF, B and C late", "50.00/3.33", fmt(schedule(jobs(0 to 100, 10 to 10, 10 to 10), "STCF")))
    check("ch7 RR q=1, three 5s", "14.00/1.00", fmt(schedule(jobs(0 to 5, 0 to 5, 0 to 5), "RR")))
    check("hw Q1 FIFO 3 x 200", "400.00/200.00", fmt(schedule(jobs(0 to 200, 0 to 200, 0 to 200), "FIFO")))
    check("hw Q2 SJF 100,200,300", "333.33/133.33", fmt(schedule(jobs(0 to 100, 0 to 200, 0 to 300), "SJF")))
    check("hw Q3 RR q=1 100,200,300", "465.67/1.00", fmt(schedule(jobs(0 to 100, 0 to 200, 0 to 300), "RR")))
    val ch22 = listOf(0, 1, 2, 0, 1, 3, 0, 3, 1, 2, 1)
    check("ch22 FIFO hits", 4, hits(ch22, 3, "FIFO"))
    check("ch22 LRU hits", 6, hits(ch22, 3, "LRU"))
    check("ch22 OPT hits", 6, hits(ch22, 3, "OPT"))
    val belady = listOf(1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5)
    check("Belady FIFO 3 frames: 9 faults", 9, belady.size - hits(belady, 3, "FIFO"))
    check("Belady FIFO 4 frames: 10 faults", 10, belady.size - hits(belady, 4, "FIFO"))
    return ok
}

fun main(args: Array<String>) {
    when (args.getOrNull(0)) {
        "sched" -> schedTable(readJobs(args[1]), args.getOrNull(2)?.toInt() ?: 1)
        "page" -> pageTable(readRefs(args[1]), args[2].toInt())
        "test" -> if (!selfTest()) kotlin.system.exitProcess(1)
        else -> { System.err.println("usage: OsSim sched FILE [quantum] | page FILE FRAMES | test"); kotlin.system.exitProcess(2) }
    }
}
