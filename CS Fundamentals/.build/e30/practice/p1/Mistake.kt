class Memory(size: Int) {
    val bytes = ByteArray(size)

    fun putString(addr: Int, s: String) {
        val utf8 = s.encodeToByteArray()
        utf8.copyInto(bytes, addr)
        bytes[addr + utf8.size] = 0
    }

    fun putInt(addr: Int, v: Int) {
        for (i in 0 until 4) bytes[addr + i] = (v ushr (8 * i)).toByte()
    }

    fun elementAddress(base: Int, index: Int, elemSize: Int): Int = base + index * elemSize

    // Mistake: a byte >= 0x80 is negative in Kotlin, and toInt() sign-extends it over the other bytes
    fun readInt(addr: Int): Int {
        var v = 0
        for (i in 0 until 4) v = v or (bytes[addr + i].toInt() shl (8 * i))
        return v
    }

    fun strlen(addr: Int): Int {
        var n = 0
        while (bytes[addr + n] != 0.toByte()) n++
        return n
    }

    fun readString(addr: Int): String = bytes.decodeToString(addr, addr + strlen(addr))
}
