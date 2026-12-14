/** Unsigned LEB128 bytes for n >= 0, each in 0..255. */
fun encode(n: Long): List<Int> = TODO("7 bits at a time, low first; 0x80 on all but the last")

/** Reads one number at start. Returns (value, index just after its last byte). */
fun decode(bytes: List<Int>, start: Int): Pair<Long, Int> = TODO("accumulate 7 bits per byte until the top bit is clear")
