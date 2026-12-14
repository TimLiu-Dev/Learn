package raft

val CHAOS = Faults(loss = 0.10, duplicate = 0.10, minDelay = 2, maxDelay = 30)

/** 4 s of chaos (crashes, reboots, partitions) on a lossy network. Then the chaos stops: heal, restart, settle for 4 s. */
fun chaos(seed: Long, bugs: Set<Bug> = emptySet(), faults: Faults = CHAOS): Cluster {
    val c = Cluster(seed, n = 5, faults = faults, bugs = bugs, clientCount = 3)
    c.start()
    for (t in 100L..4_000L step 100) {
        c.runUntil(t)
        val victim = c.world.rnd.nextInt(c.n)
        when (c.world.rnd.nextInt(6)) {
            0 -> if (!c.isUp(victim)) c.restart(victim)
                 else if ((0 until c.n).count { !c.isUp(it) } < 2) c.crash(victim)
            1 -> if (!c.isUp(victim)) c.restart(victim)
            2 -> c.partition((0 until c.n).filter { c.world.rnd.nextBoolean() }.toSet())
            3 -> c.heal()
            4 -> if (c.isUp(victim)) {                              // a quick reboot, 1-30 ms later
                c.crash(victim)
                c.world.schedule(1L + c.world.rnd.nextInt(30)) { if (!c.isUp(victim)) c.restart(victim) }
            }
            else -> {}
        }
    }
    for (client in c.clients) client.active = false
    c.world.faults = Faults()
    c.heal()
    for (id in 0 until c.n) if (!c.isUp(id)) c.restart(id)
    c.runUntil(8_000)
    return c
}

/** Exactly once: each client's k-th acknowledged increment must have returned k. */
fun exactlyOnce(c: Cluster): List<String> = c.clients.mapNotNull { client ->
    val expected = (1..client.results.size).map { it.toString() }
    if (client.results == expected) null else "Exactly once: client ${client.id} got ${client.results.take(12)}"
}

/** After the chaos stops, every node holds the same log, has committed all of it, and has the same KV data. */
fun converged(c: Cluster): List<String> {
    val first = c.nodes[0]
    val same = c.nodes.all { it.log == first.log && it.commitIndex == first.log.size && it.kv.data == first.kv.data }
    return if (same) emptyList() else listOf("Not converged: commit ${c.nodes.map { it.commitIndex }}, log ${c.nodes.map { it.log.size }}")
}

fun verdict(c: Cluster) = c.check.violations + exactlyOnce(c) + converged(c)

fun sweep(label: String, bugs: Set<Bug>, seeds: LongRange) {
    var failed = 0
    var first = ""
    for (seed in seeds) {
        val v = verdict(chaos(seed, bugs))
        if (v.isNotEmpty()) { failed++; if (first.isEmpty()) first = "first: seed $seed, ${v[0]}" }
    }
    println("%-20s %5d of %d seeds fail  %s".format(label, failed, seeds.count(), first))
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "stats") {
        var sent = 0L; var lost = 0L; var dup = 0L; var el = 0L; var sd = 0L; var rep = 0L; var red = 0L; var ret = 0L; var acked = 0L
        for (seed in 1L..200L) {
            val c = chaos(seed)
            sent += c.world.sent; lost += c.world.lost; dup += c.world.duplicated
            el += c.elections; sd += c.stepDowns; rep += c.repairs; red += c.redirects; ret += c.retries
            acked += c.clients.sumOf { it.results.size }
        }
        println("200 chaos seeds: $sent messages sent, $lost lost, $dup duplicated; $el elections, $sd step-downs, " +
            "$rep log repairs; $acked client commands acknowledged after $red redirects and $ret timeouts")
        return
    }
    println("== 300 chaos seeds each: 10% loss, 10% duplication, 2-30 ms delays, crashes, partitions")
    sweep("correct", emptySet(), 1L..300L)
    for (bug in Bug.entries) sweep(bug.name, setOf(bug), 1L..300L)
    if (args.firstOrNull() == "long") for (bug in listOf(Bug.FORGET_VOTE, Bug.OLD_TERM_COMMIT)) sweep(bug.name, setOf(bug), 1L..5000L)
}
