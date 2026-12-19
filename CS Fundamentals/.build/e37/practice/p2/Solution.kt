class Scheduler(private val quantum: Int = 1) {
    private val ready = ArrayDeque<Pair<String, Iterator<String>>>()

    fun spawn(name: String, body: suspend SequenceScope<String>.() -> Unit) {
        ready.addLast(name to iterator(body))      // nothing runs until the scheduler says so
    }

    fun run(): List<String> {
        val log = mutableListOf<String>()
        while (ready.isNotEmpty()) {
            val (name, task) = ready.removeFirst()
            var finished = false
            for (step in 1..quantum) {
                if (!task.hasNext()) { finished = true; break }   // runs the task to its next yield
                log += "$name:${task.next()}"
            }
            if (!finished) ready.addLast(name to task)            // a context switch
        }
        return log
    }
}
