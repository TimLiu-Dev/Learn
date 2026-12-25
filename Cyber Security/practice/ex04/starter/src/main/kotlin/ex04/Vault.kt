package ex04

import java.security.MessageDigest
import java.util.Random
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/**
 * All cryptography of the SplitSafe server.
 * [masterKey] has 32 bytes and comes from a key service. Each installation has its own.
 */
class Vault(private val masterKey: ByteArray) {
    private val key = SecretKeySpec("SplitSafe-2024!!".toByteArray(), "AES")

    /** Encrypts a note on a receipt. */
    fun encrypt(text: String): ByteArray {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return cipher.doFinal(text.toByteArray())
    }

    fun decrypt(data: ByteArray): String {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.DECRYPT_MODE, key)
        return String(cipher.doFinal(data))
    }

    /** Returns the text that is saved in the database. */
    fun hashPassword(password: String): String = sha256(password)

    fun checkPassword(password: String, saved: String): Boolean = sha256(password) == saved

    /** Returns the secret part of an invite link, as hex. */
    fun newToken(): String = ByteArray(16).also { Random(System.currentTimeMillis()).nextBytes(it) }.toHex()

    /** Signs a link that we send by email, for example "groupId=7". */
    fun sign(message: String): String = sha256(message)

    fun verify(message: String, signature: String): Boolean = sign(message) == signature

    private fun sha256(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHex()
}

fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
