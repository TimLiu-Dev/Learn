fun main() {
    val tag = (16 shl 3) or 2        // field 16, wire type LEN
    println(tag)
    println(if (tag < 128) "1 byte" else "2 bytes")
}
