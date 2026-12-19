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

    fun elementAddress(base: Int, index: Int, elemSize: Int): Int = base + index * elemSize

    fun readInt(addr: Int): Int {
        var v = 0
        for (i in 0 until 4) v = v or ((bytes[addr + i].toInt() and 0xFF) shl (8 * i))  // and 0xFF: bytes are signed
        return v
    }

    fun strlen(addr: Int): Int {
        var n = 0
        while (bytes[addr + n] != 0.toByte()) n++    // no terminator? the ByteArray throws; C keeps reading
        return n
    }

    fun readString(addr: Int): String = bytes.decodeToString(addr, addr + strlen(addr))
}
