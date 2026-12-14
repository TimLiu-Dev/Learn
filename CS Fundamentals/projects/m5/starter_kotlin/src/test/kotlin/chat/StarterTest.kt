package chat

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The testing style for this project: plain functions (parsing, framing, tokens, a room with fake
// members) tested without sockets. The checker covers the sockets.
class StarterTest {
    @Test
    fun `options have the spec's defaults`() {
        val o = parseOptions(arrayOf("--tcp-port", "0", "--http-port", "0", "--users", "users.txt"))
        assertEquals(Path.of("users.txt"), o.usersFile)
        assertEquals(1024, o.maxQueue)
    }

    @Test
    fun `a missing --users is a usage error`() {
        assertFailsWith<UsageError> { parseOptions(arrayOf("--tcp-port", "0", "--http-port", "0")) }
    }

    @Test
    fun `JOIN parses into a command`() {           // fails until you write parseCommand
        assertEquals(Command.Join("lobby"), parseCommand("JOIN lobby"))
    }
}
