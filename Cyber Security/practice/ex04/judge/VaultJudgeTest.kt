package ex04

import java.security.MessageDigest
import java.util.Random
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.system.measureTimeMillis
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Plays the attacker. It knows your source code, but not the master key. */
class VaultJudgeTest {
    private val vault = Vault(ByteArray(32) { it.toByte() })
    private val otherVault = Vault(ByteArray(32) { (it + 1).toByte() })
    private fun sha256(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHex()

    @Test
    fun `honest use still works`() {
        val note = "Dinner with Ben, 45 euros, paid in cash"
        assertEquals(note, vault.decrypt(vault.encrypt(note)))
        val saved = vault.hashPassword("correct horse")
        assertTrue(vault.checkPassword("correct horse", saved))
        assertFalse(vault.checkPassword("wrong horse", saved))
        assertTrue(vault.verify("groupId=7", vault.sign("groupId=7")))
        assertFalse(vault.verify("groupId=8", vault.sign("groupId=7")))
    }

    @Test
    fun `attack - read a note with the key from the source code`() {
        val stolen = vault.encrypt("Dr. Weber, dentist")
        val text = runCatching {
            Cipher.getInstance("AES").run {
                init(Cipher.DECRYPT_MODE, SecretKeySpec("SplitSafe-2024!!".toByteArray(), "AES"))
                String(doFinal(stolen))
            }
        }.getOrNull()
        assertNotEquals("Dr. Weber, dentist", text, "The attacker read the note")
        assertTrue(runCatching { otherVault.decrypt(stolen) }.isFailure, "Another installation, with another master key, can read the note")
    }

    @Test
    fun `attack - see which notes are equal`() {
        assertNotEquals(vault.encrypt("approve").toHex(), vault.encrypt("approve").toHex(), "Equal notes look equal in the database")
    }

    @Test
    fun `attack - change encrypted data`() {
        val data = vault.encrypt("pay Ben 10 euros, not more")
        for (i in data.indices) {
            val changed = data.copyOf().also { it[i] = (it[i].toInt() xor 1).toByte() }
            assertTrue(runCatching { vault.decrypt(changed) }.isFailure, "Byte $i was changed, and decrypt did not notice")
        }
    }

    @Test
    fun `attack - crack a stolen password table`() {
        assertNotEquals(vault.hashPassword("sunshine1"), vault.hashPassword("sunshine1"), "Equal passwords have equal hashes")
        val saved = vault.hashPassword("sunshine1")
        val millis = (1..3).minOf { measureTimeMillis { vault.checkPassword("sunshine1", saved) } }
        assertTrue(millis >= 20, "One guess takes only $millis ms. That is far too cheap for an attacker")
    }

    @Test
    fun `attack - guess an invite token`() {
        val before = System.currentTimeMillis()
        val token = vault.newToken()
        val guesses = (before - 5..System.currentTimeMillis() + 5).map { ms -> ByteArray(16).also { Random(ms).nextBytes(it) }.toHex() }
        assertFalse(token in guesses, "The attacker guessed the token from the time of the invitation")
        assertTrue(token.length >= 32, "A token needs at least 16 random bytes, which are 32 hex characters")
        assertEquals(1000, List(1000) { vault.newToken() }.toSet().size, "Some tokens are equal")
    }

    @Test
    fun `attack - forge a signed link`() {
        assertFalse(vault.verify("groupId=8", sha256("groupId=8")), "Everyone can compute this signature, because no key is involved")
        assertFalse(otherVault.verify("groupId=7", vault.sign("groupId=7")), "The signature does not depend on the master key")
    }
}
