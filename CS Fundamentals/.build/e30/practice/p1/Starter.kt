class Memory(size: Int) {
    val bytes = ByteArray(size)

    // Given: writes the UTF-8 bytes of s, then a terminating 0, as C's "string literal" does
    fun putString(addr: Int, s: String) {
        val utf8 = s.encodeToByteArray()
        utf8.copyInto(bytes, addr)
        bytes[addr + utf8.size] = 0
    }

    // Given: little-endian, least significant byte at the lowest address
    fun putInt(addr: Int, v: Int) {
        for (i in 0 until 4) bytes[addr + i] = (v ushr (8 * i)).toByte()
    }

    fun elementAddress(base: Int, index: Int, elemSize: Int): Int =
        TODO("pointer arithmetic: p + index moves index elements, not index bytes")

    fun readInt(addr: Int): Int =
        TODO("rebuild the int from 4 bytes, least significant first")

    fun strlen(addr: Int): Int =
        TODO("count bytes until the first 0")

    fun readString(addr: Int): String =
        TODO("decode the bytes before the first 0 as UTF-8")
}
