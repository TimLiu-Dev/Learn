fun main() {
    var cur = 0
    var used = 0
    for (bit in listOf(1, 0, 1)) {       // three bits, most significant first
        cur = (cur shl 1) or bit
        used++
    }
    val lastByte = cur shl (8 - used)    // flush: pad the byte with zeros on the right
    println(lastByte)
}
