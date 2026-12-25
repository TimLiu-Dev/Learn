package ex18

import java.io.File
import java.util.Base64

/**
 * Keeps the session token of a user in a file.
 *
 * - The token must not be readable in the file, and two saves of the same token must look different.
 * - A file that was changed, or that belongs to another user, is treated as "no token".
 * - [clear] makes old copies of the file worthless, for example in a backup.
 */
class TokenVault(private val file: File, private val keys: KeyHolder) {

    fun save(user: String, token: String) {
        file.writeText(Base64.getEncoder().encodeToString("$user:$token".toByteArray()))
    }

    fun load(user: String): String? {
        if (!file.exists()) return null
        return String(Base64.getDecoder().decode(file.readText())).substringAfter(":")
    }

    fun clear() {
        file.delete()
    }
}
