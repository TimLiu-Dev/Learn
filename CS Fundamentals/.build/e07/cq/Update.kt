import java.util.concurrent.atomic.AtomicInteger

fun main() {
    val a = AtomicInteger(5)
    val first = a.getAndUpdate { it * 2 }
    val second = a.updateAndGet { it + 1 }
    println("$first $second")
}
