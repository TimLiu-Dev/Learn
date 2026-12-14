// MLFQ with three queues: does a long CPU-bound job starve behind two chatty ones?
class Task(val name: String, val arrival: Int, var work: Int, val burst: Int, val io: Int) {
    var level = 0          // 0 = top queue
    var used = 0           // ticks used at this level (the allotment)
    var sinceIo = 0
    var blockedUntil = -1
    var ran = 0            // ticks of CPU received while the chatty jobs are around
}

// rule4 = true: count every tick toward the allotment (OSTEP Rule 4).
// rule4 = false: giving up the CPU before the allotment resets it (old Rules 4a/4b).
fun mlfq(boostEvery: Int?, rule4: Boolean, until: Int = 400): String {
    val allotment = 10
    val tasks = listOf(
        Task("A", 0, 300, Int.MAX_VALUE, 0),   // CPU-bound, never does I/O
        Task("B", 100, 10_000, 9, 1),          // runs 9 ticks, then 1 tick of I/O, forever
        Task("C", 100, 10_000, 9, 1))
    val queues = List(3) { ArrayDeque<Task>() }
    for (t in 0 until until) {
        tasks.filter { it.arrival == t || it.blockedUntil == t }.forEach { queues[it.level].addLast(it) }
        if (boostEvery != null && t > 0 && t % boostEvery == 0) {      // Rule 5: everyone to the top
            val all = queues.flatten(); queues.forEach { it.clear() }
            all.forEach { it.level = 0; it.used = 0; queues[0].addLast(it) }
        }
        val q = queues.firstOrNull { it.isNotEmpty() } ?: continue    // Rule 1: highest queue wins
        val task = q.first()                                          // Rule 2: round robin within it
        task.work--; task.used++; task.sinceIo++
        if (t >= 100) task.ran++
        q.removeFirst()
        when {
            task.work == 0 -> Unit
            task.used == allotment -> {                                  // allotment spent: move down
                task.level = minOf(task.level + 1, 2); task.used = 0
                queues[task.level].addLast(task)
            }
            task.sinceIo == task.burst -> {                              // gives up the CPU for I/O
                task.sinceIo = 0; task.blockedUntil = t + 1 + task.io
                if (!rule4) task.used = 0                                // Rule 4b: allotment reset
            }
            else -> q.addFirst(task)                                     // keeps running
        }
    }
    return tasks.joinToString("  ") { "${it.name}=${it.ran}" }
}

fun main() {
    println("CPU ticks received in t=100..399 (300 ticks in all)")
    println("rules 4a/4b, no boost:   " + mlfq(boostEvery = null, rule4 = false))
    println("rules 4a/4b, boost 100:  " + mlfq(boostEvery = 100, rule4 = false))
    println("rule 4, no boost:        " + mlfq(boostEvery = null, rule4 = true))
    println("rule 4, boost 100:       " + mlfq(boostEvery = 100, rule4 = true))
}
