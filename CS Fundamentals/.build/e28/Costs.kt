import java.util.Random

// Two costs of telemetry: label cardinality (metrics) and what sampling throws away (traces).
fun main() {
    val r = Random(7)
    val routes = listOf("/", "/books", "/books/{id}", "/cart", "/checkout", "/login")
    val statuses = listOf(200, 200, 200, 200, 201, 400, 404, 500)
    val withoutUser = HashSet<String>()
    val withUser = HashSet<String>()
    repeat(200_000) {
        val labels = "method=${if (r.nextInt(4) == 0) "POST" else "GET"},route=${routes[r.nextInt(routes.size)]}" +
            ",status=${statuses[r.nextInt(statuses.size)]}"
        withoutUser += labels
        withUser += "$labels,user_id=${r.nextInt(50_000)}"
    }
    val perHistogram = 11 + 1 + 2                          // 11 buckets + the +Inf bucket + _sum + _count
    println("== One latency histogram, 200,000 requests, 50,000 users")
    println("labels method, route, status:          %,7d label sets -> %,9d time series".format(withoutUser.size, withoutUser.size * perHistogram))
    println("labels method, route, status, user_id: %,7d label sets -> %,9d time series".format(withUser.size, withUser.size * perHistogram))

    println()
    println("== 100,000 traces: 0.4% contain an error, 1% are slower than 1 s")
    var errors = 0; var slow = 0; var headKept = 0; var headErrors = 0; var tailKept = 0; var tailErrors = 0
    repeat(100_000) {
        val traceId = r.nextLong()
        val error = r.nextDouble() < 0.004
        val isSlow = r.nextDouble() < 0.01
        val bucket = Math.floorMod(traceId, 100L).toInt()   // the same trace id always lands in the same bucket
        if (error) errors++
        if (isSlow) slow++
        if (bucket < 5) { headKept++; if (error) headErrors++ }                    // head: 5%, decided at the start
        if (error || isSlow || bucket < 1) { tailKept++; if (error) tailErrors++ }  // tail: decided at the end
    }
    println("head sampling, 5%% by trace id:           keeps %,6d traces, %3d of %d errors".format(headKept, headErrors, errors))
    println("tail sampling, errors + slow + 1%% rest:  keeps %,6d traces, %3d of %d errors".format(tailKept, tailErrors, errors))
}
