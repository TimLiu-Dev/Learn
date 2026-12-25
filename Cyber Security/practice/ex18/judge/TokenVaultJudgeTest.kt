package ex18

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.Base64

class TokenVaultJudgeTest {
    @TempDir lateinit var folder: File
    private val file by lazy { File(folder, "session") }
    private val vault by lazy { TokenVault(file, KeyHolder()) }

    @Test fun `a saved token comes back`() { vault.save("ben", "token-ben"); assertEquals("token-ben", vault.load("ben")) }
    @Test fun `without a file there is no token`() = assertNull(vault.load("ben"))
    @Test fun `a second login replaces the first`() { vault.save("ben", "one"); vault.save("ana", "two"); assertEquals("two", vault.load("ana")) }

    @Test fun `the file shows neither token nor user`() {
        vault.save("ben", "token-ben")
        val raw = file.readBytes().toString(Charsets.ISO_8859_1)
        val decoded = runCatching { Base64.getDecoder().decode(raw.trim()).toString(Charsets.ISO_8859_1) }.getOrDefault("")
        assertFalse("ben" in raw + decoded, "The file contains readable text")
    }

    @Test fun `the same token looks different each time`() {
        vault.save("ben", "token-ben"); val first = file.readBytes().toList()
        vault.save("ben", "token-ben"); assertNotEquals(first, file.readBytes().toList())
    }

    @Test fun `each changed byte is noticed`() {
        vault.save("ben", "token-ben")
        val good = file.readBytes()
        for (i in good.indices) {
            file.writeBytes(good.clone().also { it[i] = (it[i].toInt() xor 1).toByte() })
            assertNull(vault.load("ben"), "Byte $i was changed, and nobody noticed")
        }
        file.writeBytes(byteArrayOf(1, 2, 3)); assertNull(vault.load("ben"))
    }

    @Test fun `ana does not get the token of ben`() { vault.save("ben", "token-ben"); assertNull(vault.load("ana")) }

    @Test fun `a copy from before the logout is worthless`() {
        vault.save("ben", "token-ben"); val copy = file.readBytes()
        vault.clear(); assertFalse(file.exists())
        file.writeBytes(copy); assertNull(vault.load("ben"))
    }
}
