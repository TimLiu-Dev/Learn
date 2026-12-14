fun zigzag(n: Int): Int = TODO("(n shl 1) xor (n shr 31)")

fun unzigzag(z: Int): Int = TODO("undo it: shift right without sign extension, then flip if the low bit was 1")

fun varint(v: Long): ByteArray = TODO("7 bits per byte, low bits first, 0x80 on every byte but the last")

fun records(b: ByteArray): List<String> = TODO("read tag varints; skip VARINT, I64 (8), LEN (length + bytes), I32 (4)")
