// mm.c's rounding: room for an 8-byte header and footer, then up to a multiple of 16
fun blockSize(n: Int) = (n + 2 * 8 + 15) and 15.inv()

fun main() {
    println(listOf(1, 16, 17, 40).map(::blockSize))
}
