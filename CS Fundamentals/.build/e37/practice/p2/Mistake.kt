class Scheduler(private val quantum: Int = 1) {
    private val ready = ArrayDeque<Pair<String, Iterator<String>>>()

    fun spawn(name: String, body: suspend SequenceScope<String>.() -> Unit) {
        ready.addLast(name to iterator(body))
    }

    fun run(): List<String> {
        val log = mutableListOf<String>()
        while (ready.isNotEmpty()) {
            val (name, task) = ready.removeFirst()
            var step = 0
            while (step < quantum && task.hasNext()) { log += "$name:${task.next()}"; step++ }
            if (task.hasNext()) ready.addLast(name to task)       // runs the next step early
        }
        return log
    }
}
