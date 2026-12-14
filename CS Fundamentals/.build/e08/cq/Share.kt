data class Cons(val head: Int, val tail: Cons?)

fun main() {
    val a = Cons(2, Cons(1, null))
    val b = Cons(3, a)
    val c = b.copy(head = 9)
    println("${c.tail === a} ${c == b} ${b.tail == a}")
}
