class ProbeTracker(private val failureThreshold: Int, private val successThreshold: Int) {
    var healthy = false
        private set

    fun record(ok: Boolean): Boolean {
        TODO("count consecutive results of the same kind; flip healthy when a run reaches its threshold")
    }
}
