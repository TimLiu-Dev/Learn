package chat

import java.nio.file.Files
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UsersAndWatcherTest {
    private fun usersFile(vararg lines: String) =
        Files.createTempFile("users", ".txt").also { Files.writeString(it, lines.joinToString("\n")) }

    @Test
    fun `a users line checks its own password with its own iteration count`() {
        val salt = ByteArray(16) { it.toByte() }
        val hash = pbkdf2("secret", salt, 1000)
        val b64 = Base64.getEncoder()
        val store = UserStore.load(usersFile("# comment", "", "ann:1000:${b64.encodeToString(salt)}:${b64.encodeToString(hash)}"))
        assertTrue(store.verify("ann", "secret"))
        assertFalse(store.verify("ann", "Secret"))
        assertFalse(store.verify("bob", "secret"), "unknown user")
    }

    @Test
    fun `a malformed line names its line number`() {
        val e = assertFailsWith<UsageError> { UserStore.load(usersFile("# header", "ann:lots:AAAA:BBBB")) }
        assertTrue("line 2" in e.message!!, e.message)
    }

    @Test
    fun `a watcher gets the room's events with consecutive ids`() {
        val room = Room("r")
        val watcher = Watcher(10)
        room.watch(watcher)
        val member = object : Member {
            override val name = "ann"
            override val isOpen = true
            override fun reply(line: String) {}
            override fun deliver(seq: Long, line: String) {}
        }
        room.join(member)
        room.say(member, "hi")
        assertEquals("id: 1\ndata: JOINED r ann\n\n", watcher.outbox.take())
        assertEquals("id: 2\ndata: MSG r ann hi\n\n", watcher.outbox.take())
    }
}
