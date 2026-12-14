import java.security.InvalidAlgorithmParameterException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// AES-GCM with the JDK: nonce, tag, associated data, and what tampering looks like.
val rng = SecureRandom()

fun main() {
    val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey() // a fresh test key, never printed

    val nonce = ByteArray(12).also(rng::nextBytes)      // 96-bit nonce, the size GCM is built for
    val aad = "invoice-42 v1".toByteArray()             // authenticated, not secret
    val plain = "pay 100 EUR to Ana".toByteArray()

    val enc = Cipher.getInstance("AES/GCM/NoPadding")
    enc.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
    enc.updateAAD(aad)
    val sealed = enc.doFinal(plain)                     // ciphertext followed by a 16-byte tag
    println("plaintext   ${plain.size} bytes, sealed ${sealed.size} bytes (${plain.size} ciphertext + ${sealed.size - plain.size} tag)")
    println("open        ${open(key, nonce, aad, sealed).decodeToString()}")

    val flipped = sealed.copyOf().also { it[4] = (it[4].toInt() xor 1).toByte() } // one bit of the ciphertext
    println("bit flip    ${attempt(key, nonce, aad, flipped)}")
    println("other aad   ${attempt(key, nonce, "invoice-42 v2".toByteArray(), sealed)}")
    val otherNonce = nonce.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }
    println("other nonce ${attempt(key, otherNonce, aad, sealed)}")

    // The JDK refuses to encrypt twice with one Cipher object and the same key and nonce
    try {
        enc.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
        println("reuse       allowed")
    } catch (e: InvalidAlgorithmParameterException) {
        println("reuse       ${e::class.simpleName}: ${e.message}")
    }
    println("nonce       ${nonce.size} bytes, stored in the clear next to the ciphertext")
}

fun open(key: SecretKey, nonce: ByteArray, aad: ByteArray, sealed: ByteArray): ByteArray =
    Cipher.getInstance("AES/GCM/NoPadding").run {
        init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, nonce))
        updateAAD(aad)
        doFinal(sealed)                                 // checks the tag before returning anything
    }

fun attempt(key: SecretKey, nonce: ByteArray, aad: ByteArray, sealed: ByteArray): String =
    try {
        "opened?! " + open(key, nonce, aad, sealed).decodeToString()
    } catch (e: Exception) {
        "${e::class.simpleName}: ${e.message}"
    }
