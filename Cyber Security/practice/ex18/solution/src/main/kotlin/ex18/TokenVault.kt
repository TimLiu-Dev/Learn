package ex18

import java.io.File
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

class TokenVault(private val file: File, private val keys: KeyHolder) {

    fun save(user: String, token: String) {
        keys.create()   // a new key for each login
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        keys.start(cipher, Cipher.ENCRYPT_MODE)   // the provider chooses a new random IV
        cipher.updateAAD(user.toByteArray())      // binds the text to this user
        file.writeBytes(cipher.iv + cipher.doFinal(token.toByteArray()))
    }

    fun load(user: String): String? {
        if (!file.exists()) return null
        val bytes = file.readBytes()
        if (bytes.size <= IV_BYTES) return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            keys.start(cipher, Cipher.DECRYPT_MODE, GCMParameterSpec(128, bytes, 0, IV_BYTES))
            cipher.updateAAD(user.toByteArray())
            String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES))
        } catch (e: GeneralSecurityException) {
            null   // changed, or for another user
        } catch (e: IllegalStateException) {
            null   // the key is gone
        }
    }

    fun clear() {
        keys.delete()
        file.delete()
    }

    private companion object { const val IV_BYTES = 12 }
}
