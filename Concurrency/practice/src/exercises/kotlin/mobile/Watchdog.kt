package mobile

import java.util.concurrent.Executor

/** Calls onStall once each time [main] does not answer within [limitMs]. */
class Watchdog(
    private val main: Executor,
    private val limitMs: Long,
    private val onStall: () -> Unit,
) : AutoCloseable {
    // TODO: on a background thread, repeat: post a ping to main, wait up to limitMs,
    //  report if there was no answer, then wait for the stall to end before pinging again

    override fun close() {
        // TODO: stop the background thread
    }
}
