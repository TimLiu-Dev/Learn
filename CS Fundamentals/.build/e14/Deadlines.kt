// Client -> A -> B -> C, in virtual time. Each service does some work, then calls the next one.
// Per-hop timeouts: every caller waits up to 1000 ms from the moment it calls.
// Propagated deadline: every hop passes on what's left of the client's 1000 ms, as gRPC's grpc-timeout header does.
val NAME = listOf("A", "B", "C")
val WORK = listOf(200, 300, 800)                         // ms of work in each service
const val TIMEOUT = 1000
var lastBusy = 0                                         // when the last service stopped working

data class Reply(val status: String, val at: Int)

fun serve(i: Int, start: Int, deadline: Int, propagate: Boolean): Reply {
    val end = start + WORK[i]
    if (propagate && end > deadline) {                   // the server checks its deadline and stops
        lastBusy = maxOf(lastBusy, deadline)
        println("  %s: started at %4d, deadline hit at %4d -> DEADLINE_EXCEEDED, stops work".format(NAME[i], start, deadline))
        return Reply("DEADLINE_EXCEEDED", deadline)
    }
    lastBusy = maxOf(lastBusy, end)
    if (i == NAME.lastIndex) {
        println("  %s: worked %4d-%4d -> OK".format(NAME[i], start, end))
        return Reply("OK", end)
    }
    val downstreamDeadline = if (propagate) deadline else end + TIMEOUT
    println("  %s: worked %4d-%4d, calls %s with grpc-timeout: %dm".format(NAME[i], start, end, NAME[i + 1], downstreamDeadline - end))
    val r = serve(i + 1, end, downstreamDeadline, propagate)
    if (r.at > downstreamDeadline) {
        println("  %s: gave up on %s at %4d -> DEADLINE_EXCEEDED".format(NAME[i], NAME[i + 1], downstreamDeadline))
        return Reply("DEADLINE_EXCEEDED", downstreamDeadline)
    }
    println("  %s: got %s from %s at %4d, replies".format(NAME[i], r.status, NAME[i + 1], r.at))
    return r
}

fun run(propagate: Boolean) {
    println(if (propagate) "Propagated deadline:" else "Per-hop timeouts:")
    lastBusy = 0
    val r = serve(0, 0, TIMEOUT, propagate)
    val client = if (r.at <= TIMEOUT) "${r.status} at ${r.at}" else "DEADLINE_EXCEEDED at $TIMEOUT (gave up)"
    println("  client: %s; servers busy until %d, %d ms after the client stopped waiting".format(
        client, lastBusy, maxOf(0, lastBusy - TIMEOUT)))
}

fun main() {
    run(false)
    run(true)
}
