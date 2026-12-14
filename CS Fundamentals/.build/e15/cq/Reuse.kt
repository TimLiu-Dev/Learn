fun xor(a: ByteArray, b: ByteArray) = ByteArray(a.size) { (a[it].toInt() xor b[it].toInt()).toByte() }

fun main() {
    val keystream = byteArrayOf(91, 7, 33, 120, 4, 66)   // same key + same nonce = same keystream
    val c1 = xor("PAY 10".toByteArray(), keystream)
    val c2 = xor("PAY 99".toByteArray(), keystream)
    println(xor(c1, c2).joinToString("") { if (it.toInt() == 0) "." else "#" })
}
