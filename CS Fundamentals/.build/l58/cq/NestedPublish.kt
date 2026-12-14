// A bus that delivers a nested publish immediately, inside the current delivery.
class Bus {
    private val handlers = mutableListOf<(String) -> Unit>()
    fun subscribe(h: (String) -> Unit) { handlers += h }
    fun publish(e: String) = handlers.forEach { it(e) }
}

fun main() {
    val bus = Bus()
    val seen = StringBuilder()
    bus.subscribe { e -> seen.append("1$e "); if (e == "A") bus.publish("B") }
    bus.subscribe { e -> seen.append("2$e ") }
    bus.publish("A")
    println(seen.trim())
}
