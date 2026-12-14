class ProbeTracker(private val failureThreshold: Int, private val successThreshold: Int) {
    var healthy = false
        private set
    private var successes = 0          // consecutive, since the last failure
    private var failures = 0           // consecutive, since the last success

    fun record(ok: Boolean): Boolean {
        if (ok) { successes++; failures = 0 } else { failures++; successes = 0 }
        if (!healthy && successes >= successThreshold) healthy = true
        if (healthy && failures >= failureThreshold) healthy = false
        return healthy
    }
}
