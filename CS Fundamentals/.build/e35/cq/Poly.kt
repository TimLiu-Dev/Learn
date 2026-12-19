fun <T> pick(a: T, b: T): T = b

fun main() {
    val x = pick(1, "one")      // what is T here?
    println(x)
}
