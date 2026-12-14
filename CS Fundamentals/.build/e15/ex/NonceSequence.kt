import java.nio.ByteBuffer
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

// SP 800-38D's deterministic construction: 4-byte fixed field (who) + 8-byte counter (how many).
class NonceSequence(private val fixed: ByteArray) {
    init { require(fixed.size == 4) { "fixed field must be 4 bytes" } }
    private var counter = 0L

    fun next(): ByteArray {
        check(counter != Long.MAX_VALUE) { "nonce space exhausted: rotate the key" }
        return ByteBuffer.allocate(12).put(fixed).putLong(counter++).array()
    }
}

fun main() {
    val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    val nonces = NonceSequence(byteArrayOf(0, 0, 0, 42))      // this is server 42
    for (msg in listOf("first", "second", "third")) {
        val nonce = nonces.next()
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        println("${nonce.toHexString()}  ${c.doFinal(msg.toByteArray()).size} bytes sealed")
    }
}
