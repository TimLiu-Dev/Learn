// A reconciliation loop: compare desired state with the processes actually running, then act.
import kotlin.concurrent.thread

data class Desired(val replicas: Int, val version: String)

// Any process can be a replica. These are shell one-liners: warm up, say READY, then idle (60 s at most).
fun command(version: String): List<String> = when (version) {
    "bad" -> listOf("sh", "-c", "sleep 0.2; exit 1")                 // crashes before it is ever ready
    else -> listOf("sh", "-c", "sleep 0.3; echo READY; exec sleep 60")
}

class Replica(val id: Int, val version: String) {
    val process: Process = ProcessBuilder(command(version)).redirectErrorStream(true).start()
    @Volatile var ready = false
    var announced = false
    var stopping = false
    init {
        thread(isDaemon = true) { process.inputStream.bufferedReader().forEachLine { if (it == "READY") ready = true } }
    }
}

class Supervisor {
    @Volatile var desired = Desired(0, "v1")
    val replicas = mutableListOf<Replica>()
    private var nextId = 1
    private var failures = 0
    private var notBefore = 0L
    private val t0 = System.nanoTime()
    private fun now() = (System.nanoTime() - t0) / 1_000_000
    fun log(msg: String) = println("%5.1fs  %s".format(now() / 1000.0, msg))

    @Synchronized fun reconcileOnce() {
        val want = desired
        // 1. Observe: who died, who became ready?
        for (r in replicas.filter { !it.process.isAlive }) {
            replicas.remove(r)
            if (r.stopping) { log("r${r.id} ${r.version} stopped"); continue }
            failures++
            val delay = minOf(500L shl (failures - 1), 4000L)          // exponential backoff, capped
            notBefore = now() + delay
            log("r${r.id} ${r.version} exited with code ${r.process.exitValue()}; next start in ${delay} ms")
        }
        for (r in replicas.filter { it.ready && !it.announced }) { r.announced = true; failures = 0; log("r${r.id} ${r.version} ready") }

        // 2. Act, one step per tick. Rolling update: at most 1 extra replica, never fewer ready than desired.
        val current = replicas.filter { it.version == want.version && !it.stopping }
        val old = replicas.filter { it.version != want.version && !it.stopping }
        val readyNew = current.count { it.ready }
        val readyOld = old.count { it.ready }
        val canStart = now() >= notBefore
        if (old.isEmpty()) {                                           // plain scaling
            if (current.size < want.replicas && canStart) start(want.version)
            else if (current.size > want.replicas) stop(current.minBy { if (it.ready) 1 else 0 })
            return
        }
        val victim = old.minBy { if (it.ready) 1 else 0 }               // a not-ready old one goes first
        when {
            readyNew >= want.replicas -> stop(victim)                  // new ones carry the load: retire the old
            readyOld + readyNew - (if (victim.ready) 1 else 0) >= want.replicas -> stop(victim)
            current.size + old.size <= want.replicas && current.all { it.ready } && canStart -> start(want.version)
        }
    }

    private fun start(version: String) {
        val r = Replica(nextId++, version)
        replicas += r
        log("start r${r.id} $version")
    }

    private fun stop(r: Replica) {
        r.stopping = true
        r.process.destroy()                                            // SIGTERM
        log("stop r${r.id} ${r.version}")
    }

    @Synchronized fun pidOf(id: Int) = replicas.first { it.id == id }.process.pid()
}

fun main() {
    val sup = Supervisor()
    val loop = thread {
        while (!Thread.currentThread().isInterrupted) {
            sup.reconcileOnce()
            try { Thread.sleep(100) } catch (e: InterruptedException) { break }
        }
    }
    fun want(replicas: Int, version: String, thenWaitMs: Long) {
        sup.desired = Desired(replicas, version)
        sup.log("desired: $replicas x $version")
        Thread.sleep(thenWaitMs)
    }
    want(3, "v1", 1500)
    ProcessBuilder("kill", "-9", sup.pidOf(2).toString()).start().waitFor()
    sup.log("kill -9 r2")
    Thread.sleep(1500)
    want(5, "v1", 1500)
    want(2, "v1", 1000)
    want(2, "v2", 2500)
    want(2, "bad", 5000)
    want(0, "bad", 1000)
    loop.interrupt(); loop.join()
    sup.replicas.forEach { it.process.destroyForcibly() }             // leave nothing behind
}
