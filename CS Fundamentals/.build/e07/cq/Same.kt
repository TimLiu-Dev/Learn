import java.util.concurrent.atomic.AtomicReference

fun main() {
    val name = StringBuilder("ad").append("a").toString()   // "ada", built at runtime
    val ref = AtomicReference(name)
    println("${ref.get() == "ada"} ${ref.compareAndSet("ada", "grace")}")
}
