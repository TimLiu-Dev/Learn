class Scheduler(private val quantum: Int = 1) {
    private val ready = ArrayDeque<Pair<String, Iterator<String>>>()

    fun spawn(name: String, body: suspend SequenceScope<String>.() -> Unit) {
        ready.addLast(name to iterator(body))      // nothing runs until the scheduler says so
    }

    fun run(): List<String> {
        val log = mutableListOf<String>()
        TODO("round robin: up to quantum steps per turn, drop finished tasks, requeue the rest")
    }
}
