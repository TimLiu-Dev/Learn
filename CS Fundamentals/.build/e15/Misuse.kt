import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Two ways to misuse AES: reusing a GCM nonce, and ECB mode.
fun main() {
    val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    println("== One nonce, two messages (two Cipher objects, so the JDK can't stop it)")
    val nonce = ByteArray(12)                           // a "constant nonce" bug: all zeros, every time
    val p1 = "Meet at the bridge at 9pm".toByteArray()
    val p2 = "Bring the key to the boss".toByteArray()
    val c1 = gcm(key, nonce, p1)
    val c2 = gcm(key, nonce, p2)
    val x = xor(c1, c2, p1.size)                        // ciphertexts only, tags ignored
    println("c1 xor c2 == p1 xor p2 ? ${x.contentEquals(xor(p1, p2, p1.size))}")
    // An attacker who knows (or guesses) p1 gets p2 without the key:
    println("recovered p2: ${xor(x, p1, p1.size).decodeToString()}")

    println()
    println("== A 24 x 8 bitmap, one AES block (16 bytes) per pixel")
    val picture = listOf(
        "........................",
        ".####...##....####......",
        ".#.......#....#.........",
        ".###.....#....###.......",
        ".#.......#.......#......",
        ".####...###...###.......",
        "........................",
        "........................")
    val bitmap = ByteArray(24 * 8 * 16)
    for (i in 0 until 24 * 8)
        bitmap.fill(if (picture[i / 24][i % 24] == '#') 0xFF.toByte() else 0, i * 16, i * 16 + 16)

    val ecb = Cipher.getInstance("AES/ECB/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
    show("AES/ECB", ecb.doFinal(bitmap))
    val fresh = ByteArray(12).also(SecureRandom()::nextBytes)
    show("AES/GCM", gcm(key, fresh, bitmap).copyOf(bitmap.size))

    val dflt = Cipher.getInstance("AES").apply { init(Cipher.ENCRYPT_MODE, key) } // no mode, no padding named
    val out = dflt.doFinal(ByteArray(32))                    // two identical zero blocks
    println("Cipher.getInstance(\"AES\"): 32 bytes in, ${out.size} out, block 1 == block 2: " +
        out.copyOfRange(0, 16).contentEquals(out.copyOfRange(16, 32)))
}

fun gcm(key: SecretKey, nonce: ByteArray, plain: ByteArray): ByteArray =
    Cipher.getInstance("AES/GCM/NoPadding").run {
        init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        doFinal(plain)
    }

fun xor(a: ByteArray, b: ByteArray, n: Int) = ByteArray(n) { (a[it].toInt() xor b[it].toInt()).toByte() }

// Print the ciphertext as a picture: the most common repeated block is ' ', other blocks get letters
fun show(label: String, ct: ByteArray) {
    val blocks = (ct.indices step 16).map { ct.copyOfRange(it, it + 16).toHexString() }
    val count = blocks.groupingBy { it }.eachCount()
    val common = count.maxBy { it.value }.key
    val symbol = mutableMapOf<String, Char>()
    println("$label: ${count.size} distinct blocks out of ${blocks.size}")
    for (row in 0 until 8) {
        val line = (0 until 24).joinToString("") { col ->
            val b = blocks[row * 24 + col]
            if (b == common && count.getValue(b) > 1) " "
            else symbol.getOrPut(b) { 'A' + symbol.size % 26 }.toString()
        }
        println("  $line")
    }
}
