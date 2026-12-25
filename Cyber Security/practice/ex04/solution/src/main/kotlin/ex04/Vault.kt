package ex04

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.HexFormat
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * All cryptography of the SplitSafe server.
 * [masterKey] has 32 bytes and comes from a key service. Each installation has its own.
 */
class Vault(private val masterKey: ByteArray) {
    private val random = SecureRandom()

    // One key for each purpose, made from the master key. A key must not do two jobs.
    private val encryptionKey = SecretKeySpec(hmac(masterKey, "encrypt notes"), "AES")
    private val linkKey = hmac(masterKey, "sign links")

    /** Encrypts a note on a receipt. The first 12 bytes of the result are the nonce. */
    fun encrypt(text: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey)
        return cipher.iv + cipher.doFinal(text.toByteArray())
    }

    /** Throws when the data was changed or belongs to another key. */
    fun decrypt(data: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, encryptionKey, GCMParameterSpec(128, data, 0, NONCE_BYTES))
        return String(cipher.doFinal(data, NONCE_BYTES, data.size - NONCE_BYTES))
    }

    /** Returns "rounds:salt:hash". The rounds are saved, so they can be raised later. */
    fun hashPassword(password: String): String {
        val salt = ByteArray(16).also(random::nextBytes)
        return "$ROUNDS:${salt.toHex()}:${slowHash(password, salt, ROUNDS).toHex()}"
    }

    fun checkPassword(password: String, saved: String): Boolean {
        val (rounds, salt, hash) = saved.split(":")
        val actual = slowHash(password, HexFormat.of().parseHex(salt), rounds.toInt())
        return MessageDigest.isEqual(actual, HexFormat.of().parseHex(hash))
    }

    /** Returns the secret part of an invite link, as hex. */
    fun newToken(): String = ByteArray(16).also(random::nextBytes).toHex()

    /** Signs a link that we send by email, for example "groupId=7". */
    fun sign(message: String): String = hmac(linkKey, message).toHex()

    fun verify(message: String, signature: String): Boolean =
        MessageDigest.isEqual(sign(message).toByteArray(), signature.toByteArray())

    private fun slowHash(password: String, salt: ByteArray, rounds: Int): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, rounds, 256)).encoded

    private fun hmac(key: ByteArray, message: String): ByteArray =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(message.toByteArray())

    private companion object {
        const val NONCE_BYTES = 12
        const val ROUNDS = 600_000 // OWASP Password Storage Cheat Sheet, December 2026
    }
}

fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
