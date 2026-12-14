fun alignUp(n: Long, align: Long) = (n + align - 1) and (align - 1).inv()

fun main() {
    println(listOf(0L, 1L, 8L, 9L).map { alignUp(it, 8) })
}
