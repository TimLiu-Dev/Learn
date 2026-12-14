fun main() {
    val bytes = listOf(0x96, 0x01)
    var value = 0L
    var shift = 0
    for (b in bytes) {
        value = value or ((b and 0x7f).toLong() shl shift)
        shift += 7
    }
    println(value)
}
