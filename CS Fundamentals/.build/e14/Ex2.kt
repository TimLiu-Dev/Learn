// Retries inside a deadline, in virtual time. Each attempt takes 50 ms.
// Only UNAVAILABLE is retried; the backoff doubles from 100 ms; no attempt starts if the deadline would pass first.
fun run(label: String, replies: List<String>, deadline: Int) {
    println("$label (deadline $deadline ms):")
    var now = 0
    var backoff = 100
    var attempt = 0
    while (true) {
        val status = replies[minOf(attempt, replies.lastIndex)]
        now += 50
        println("  attempt %d ends at %3d ms: %s".format(attempt + 1, now, status))
        if (status != "UNAVAILABLE") { println("  -> $status"); return }
        if (now + backoff + 50 > deadline) {
            println("  -> UNAVAILABLE: no time for another attempt (next would end at ${now + backoff + 50} ms)")
            return
        }
        now += backoff
        backoff *= 2
        attempt++
    }
}

fun main() {
    val flaky = listOf("UNAVAILABLE", "UNAVAILABLE", "OK")
    run("flaky server", flaky, 1000)
    run("flaky server", flaky, 300)
    run("missing book", listOf("NOT_FOUND"), 1000)
}
