class ProbeTracker(private val failureThreshold: Int, private val successThreshold: Int) {
    var healthy = false
        private set
    private var successes = 0
    private var failures = 0

    // Counts totals, not runs: old failures add up across successes.
    fun record(ok: Boolean): Boolean {
        if (ok) successes++ else failures++
        if (!healthy && successes >= successThreshold) { healthy = true; failures = 0 }
        if (healthy && failures >= failureThreshold) { healthy = false; successes = 0 }
        return healthy
    }
}
