package proof

import kotlinx.coroutines.*
import kotlinx.coroutines.debug.DebugProbes
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.concurrent.thread

// Do not read this file first. Run a case, then find the cause from outside with jcmd.

@OptIn(ExperimentalCoroutinesApi::class)
fun main(args: Array<String>) {
    println("Case ${args[0]} is running as process ${ProcessHandle.current().pid()}. It will hang. Find out why.")
    println("It stops by itself after 5 minutes.")
    thread(isDaemon = true, name = "timer") { Thread.sleep(300_000); Runtime.getRuntime().halt(1) }
    when (args[0]) {
        "1" -> locks()
        "2" -> pool()
        else -> {
            DebugProbes.install()
            thread(isDaemon = true, name = "coroutine-dump") { Thread.sleep(3_000); DebugProbes.dumpCoroutines() }
            runBlocking { Inbox().sync() }
        }
    }
}

private fun locks() {
    val stock = Any()
    val orders = Any()
    thread(name = "checkout") { synchronized(stock) { Thread.sleep(100); synchronized(orders) { } } }
    thread(name = "refund") { synchronized(orders) { Thread.sleep(100); synchronized(stock) { } } }
}

private fun pool() {
    val pool = Executors.newFixedThreadPool(2) { Thread(it, "report-worker") }
    repeat(2) { pool.submit { pool.submit(Callable { 42 }).get() } }
}

private class Inbox {
    private val mutex = Mutex()
    suspend fun sync() = mutex.withLock { delay(10); refresh() }
    suspend fun refresh() = mutex.withLock { delay(10) }
}
